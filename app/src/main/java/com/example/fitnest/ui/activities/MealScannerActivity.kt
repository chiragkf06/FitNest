package com.example.fitnest.ui.activities

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.lifecycleScope
import com.example.fitnest.R
import com.example.fitnest.ai.FoodAnalyzerService
import com.example.fitnest.data.FitNestRepository
import com.example.fitnest.databinding.ActivityMealScannerBinding
import com.example.fitnest.model.DetectedFoodItem
import com.example.fitnest.model.FoodAnalysisResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

class MealScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMealScannerBinding
    private lateinit var repo: FitNestRepository
    private val foodAnalyzer = FoodAnalyzerService()

    private var isFlashOn = false
    private var pendingPhotoUri: Uri? = null
    private var pendingPhotoFile: File? = null
    private var targetDateKey: String = FitNestRepository.todayDateKey()

    private var currentItems = mutableListOf<DetectedFoodItem>()
    private var currentResult: FoodAnalysisResult = FoodAnalysisResult(
        mealName = "No food scanned yet",
        confidencePercent = 0,
        items = emptyList(),
        totalCalories = 0,
        proteinGrams = 0,
        carbsGrams = 0,
        fatGrams = 0,
        fiberGrams = 0,
        healthScore = 0,
        aiAdvice = "Capture a meal photo, choose from gallery, or type a food item below to analyze.",
        source = "Ready to Scan"
    )

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSystemCamera()
        } else {
            binding.tvScanStatus.text = "Camera denied"
            binding.tvAiAdvice.text = "Camera permission denied. Choose a photo from Gallery or type a food item below."
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        if (success && uri != null) {
            analyzeImageUri(uri)
        }
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            analyzeImageUri(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMealScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = FitNestRepository.getInstance(this)
        val requestedDate = intent.getStringExtra(EXTRA_DATE_KEY) ?: FitNestRepository.todayDateKey()
        val todayKey = FitNestRepository.todayDateKey()
        if (requestedDate != todayKey) {
            Toast.makeText(this, "You can only scan and log meals for today.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        targetDateKey = todayKey

        renderAnalysisResult(currentResult)
        lifecycleScope.launch {
            val profile = repo.getUserProfile()
            if (isFinishing || isDestroyed) return@launch
            binding.etFoodQuery.hint = when {
                profile.dietPreference.equals("Veg", true) || profile.dietPreference.equals("Vegan", true) ->
                    "Or type food (e.g. Paneer, Dal, 2 Roti, Oats)"
                else -> "Or type food (e.g. Chicken, Eggs, Oats, Roti)"
            }
        }

        binding.btnBack.setOnClickListener { finish() }

        binding.btnFlash.setOnClickListener { toggleTorch() }

        binding.btnCapture.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                launchSystemCamera()
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }

        binding.btnGallery.setOnClickListener {
            try {
                galleryLauncher.launch("image/*")
            } catch (_: Exception) {
                binding.tvAiAdvice.text = "No gallery app is available on this device. Type a food item below instead."
            }
        }

        binding.btnAnalyzeText.setOnClickListener { runTextAnalysis() }
        binding.etFoodQuery.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                runTextAnalysis()
                true
            } else {
                false
            }
        }

        binding.btnAddItem.setOnClickListener { showAddFoodItemDialog() }
        binding.btnEditResult.setOnClickListener { showEditResultDialog() }
        binding.btnSaveMeal.setOnClickListener { showSaveMealTypeDialog() }
    }

    private fun launchSystemCamera() {
        try {
            val dir = File(cacheDir, "meals").apply { mkdirs() }
            val file = File(dir, "meal_${System.currentTimeMillis()}.jpg")
            pendingPhotoFile = file
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
            pendingPhotoUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            binding.tvScanStatus.text = "Camera unavailable"
            binding.tvAiAdvice.text = "Camera unavailable on this device. Use Gallery or type food name below."
        }
    }

    private fun toggleTorch() {
        try {
            val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId != null) {
                isFlashOn = !isFlashOn
                cameraManager.setTorchMode(cameraId, isFlashOn)
            }
        } catch (_: Exception) {
        }
    }

    private fun analyzeImageUri(uri: Uri) {
        setScanning(true)
        lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(uri) }
            if (bitmap == null) {
                setScanning(false)
                binding.tvScanStatus.text = "Load failed"
                binding.tvAiAdvice.text = "Could not load selected image. Try another photo or type food below."
                return@launch
            }

            binding.ivFoodPreview.setImageBitmap(bitmap)
            val hint = binding.etFoodQuery.text.toString().trim().takeIf { it.isNotEmpty() }
            val result = foodAnalyzer.analyzeFoodImage(bitmap, hint)

            setScanning(false)
            currentItems = result.items.toMutableList()
            currentResult = result
            renderAnalysisResult(result)
            if (!result.isFoodFound) {
                val toastMsg = if (result.source == "Gemini API Error") {
                    result.aiAdvice
                } else {
                    "Food not found"
                }
                Toast.makeText(this@MealScannerActivity, toastMsg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun runTextAnalysis() {
        val query = binding.etFoodQuery.text.toString().trim()
        if (query.isEmpty()) {
            binding.etFoodQuery.error = "Enter food name (e.g. Oats, Banana, Eggs)"
            return
        }
        setScanning(true)
        lifecycleScope.launch {
            val result = foodAnalyzer.analyzeFoodText(query)
            setScanning(false)
            currentItems = result.items.toMutableList()
            currentResult = result
            renderAnalysisResult(result)
            if (!result.isFoodFound) {
                val toastMsg = if (result.source == "Gemini API Error") {
                    result.aiAdvice
                } else {
                    "Food not found"
                }
                Toast.makeText(this@MealScannerActivity, toastMsg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setScanning(scanning: Boolean) {
        binding.layoutScanningOverlay.visibility = if (scanning) View.VISIBLE else View.GONE
        binding.btnCapture.isEnabled = !scanning
        binding.btnAnalyzeText.isEnabled = !scanning
        binding.btnSaveMeal.isEnabled = !scanning && currentResult.isFoodFound && currentItems.isNotEmpty()
    }

    private fun renderAnalysisResult(result: FoodAnalysisResult) {
        val hasFood = result.isFoodFound && currentItems.isNotEmpty()
        val isApiError = !hasFood && result.source == "Gemini API Error"
        binding.tvScanStatus.text = when {
            isApiError -> "Scan Error"
            !hasFood && result.source == "Gemini AI Vision" -> "Food Not Found"
            else -> result.source
        }
        binding.tvMatchBadge.text = if (!hasFood) "0% Match" else "${result.confidencePercent}% Match"
        binding.tvDetectedTitle.text = when {
            hasFood -> result.mealName
            isApiError -> "Scan unavailable"
            else -> "Food not found"
        }
        binding.tvTotalCalories.text = "${result.totalCalories} kcal"
        binding.tvProteinGrams.text = "• Protein  ${result.proteinGrams} g"
        binding.tvCarbsGrams.text = "• Carbs  ${result.carbsGrams} g"
        binding.tvFatGrams.text = "• Fat  ${result.fatGrams} g"
        binding.tvMicroFiber.text = "Fiber: ${result.fiberGrams} g"
        binding.tvMicroSugar.text = "Sugar: ${result.sugarGrams} g"
        binding.tvMicroSodium.text = "Sodium: ${result.sodiumMg} mg"
        binding.tvMicroPotassium.text = "K: ${result.potassiumMg} mg"
        binding.tvMicroCalcium.text = "Ca: ${result.calciumMg} mg"
        binding.tvMicroIron.text = "Fe: ${result.ironMg} mg"
        binding.tvMicroVitaminC.text = "Vit C: ${result.vitaminCMg} mg"
        binding.tvHealthScore.text = "Health Score: ${result.healthScore}/10"
        binding.tvAiAdvice.text = result.aiAdvice
        binding.btnSaveMeal.isEnabled = hasFood

        renderChips()
    }

    private fun renderChips() {
        val addBtn = binding.btnAddItem
        binding.layoutFoodChips.removeAllViews()

        val density = resources.displayMetrics.density
        val padH = (12 * density).toInt()
        val padV = (6 * density).toInt()
        val marginEnd = (6 * density).toInt()

        currentItems.forEachIndexed { index, item ->
            val chip = TextView(this).apply {
                text = "${item.name} (${item.calories}) ×"
                setTextColor(ContextCompat.getColor(context, R.color.text_main))
                textSize = 12f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                background = ContextCompat.getDrawable(context, R.drawable.bg_pill_gray)
                setPadding(padH, padV, padH, padV)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    this.marginEnd = marginEnd
                }
                setOnClickListener {
                    if (currentItems.size > 1) {
                        currentItems.removeAt(index)
                        recalculateFromItems()
                    } else {
                        showEditResultDialog()
                    }
                }
            }
            binding.layoutFoodChips.addView(chip)
        }

        binding.layoutFoodChips.addView(addBtn)
    }

    private fun recalculateFromItems() {
        currentResult = FoodAnalyzerService.buildSummaryResult(
            mealName = currentItems.joinToString(", ") { it.name },
            items = currentItems,
            confidence = currentResult.confidencePercent,
            source = currentResult.source
        )
        renderAnalysisResult(currentResult)
    }

    private fun showAddFoodItemDialog() {
        val input = EditText(this).apply {
            hint = "Food name (e.g. Boiled Egg, Banana, Roti, Paneer)"
            setPadding(48, 32, 48, 24)
        }

        AlertDialog.Builder(this)
            .setTitle("Add Food Item (AI Lookup)")
            .setView(input)
            .setPositiveButton("Add") { _, _ ->
                val query = input.text.toString().trim()
                if (query.isEmpty()) return@setPositiveButton
                setScanning(true)
                lifecycleScope.launch {
                    val item = foodAnalyzer.lookupFoodItem(query)
                    setScanning(false)
                    if (item == null) {
                        Toast.makeText(this@MealScannerActivity, "Food not found for \"$query\"", Toast.LENGTH_SHORT).show()
                    } else {
                        currentItems.add(item)
                        recalculateFromItems()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditResultDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 20, 56, 8)
        }
        val etName = EditText(this).apply {
            hint = "Meal name"
            setText(currentResult.mealName)
        }
        val etCal = EditText(this).apply {
            hint = "Calories (kcal)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentResult.totalCalories.toString())
        }
        val etProtein = EditText(this).apply {
            hint = "Protein (g)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentResult.proteinGrams.toString())
        }
        val etCarbs = EditText(this).apply {
            hint = "Carbs (g)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentResult.carbsGrams.toString())
        }
        val etFat = EditText(this).apply {
            hint = "Fat (g)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentResult.fatGrams.toString())
        }
        container.addView(etName)
        container.addView(etCal)
        container.addView(etProtein)
        container.addView(etCarbs)
        container.addView(etFat)

        AlertDialog.Builder(this)
            .setTitle("Edit Detected Nutrients")
            .setView(container)
            .setPositiveButton("Apply") { _, _ ->
                val name = etName.text.toString().trim().ifEmpty { currentResult.mealName }
                val cal = etCal.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: currentResult.totalCalories
                val pro = etProtein.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: currentResult.proteinGrams
                val carb = etCarbs.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: currentResult.carbsGrams
                val fat = etFat.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: currentResult.fatGrams

                currentItems = mutableListOf(
                    DetectedFoodItem(
                        name = name,
                        portion = "Custom",
                        calories = cal,
                        proteinG = pro,
                        carbsG = carb,
                        fatG = fat
                    )
                )
                currentResult = currentResult.copy(
                    mealName = name,
                    items = currentItems,
                    totalCalories = cal,
                    proteinGrams = pro,
                    carbsGrams = carb,
                    fatGrams = fat,
                    isFoodFound = true,
                    healthScore = FoodAnalyzerService.calculateHealthScore(cal, pro, fat),
                    aiAdvice = FoodAnalyzerService.generateNutritionAdvice(cal, pro, carb, fat),
                    source = "Edited"
                )
                renderAnalysisResult(currentResult)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showSaveMealTypeDialog() {
        val mealTypes = arrayOf("Breakfast", "Lunch", "Snack", "Dinner")
        val requestedType = intent.getStringExtra(EXTRA_MEAL_TYPE)
        val requestedIdx = if (!requestedType.isNullOrBlank()) {
            mealTypes.indexOfFirst { it.equals(requestedType, ignoreCase = true) }
        } else {
            -1
        }
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val defaultIdx = if (requestedIdx >= 0) {
            requestedIdx
        } else {
            when (hour) {
                in 5..10 -> 0
                in 11..15 -> 1
                in 16..18 -> 2
                else -> 3
            }
        }

        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MealScannerActivity,
                android.R.layout.simple_spinner_dropdown_item,
                mealTypes
            )
            setSelection(defaultIdx)
            setPadding(48, 24, 48, 8)
        }

        AlertDialog.Builder(this)
            .setTitle("Log Meal to Firebase")
            .setMessage("${currentResult.mealName}\n${currentResult.totalCalories} kcal • ${currentResult.proteinGrams}g protein")
            .setView(spinner)
            .setPositiveButton("Save Meal") { _, _ ->
                val idx = spinner.selectedItemPosition.coerceIn(0, mealTypes.lastIndex)
                val selectedType = mealTypes[idx]
                saveMealToDatabase(selectedType)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveMealToDatabase(mealType: String) {
        val todayKey = FitNestRepository.todayDateKey()
        if (targetDateKey != todayKey) {
            Toast.makeText(this, "You can only scan and log meals for today.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!currentResult.isFoodFound || currentItems.isEmpty()) {
            Toast.makeText(this, "Food not found. Scan or enter a valid meal first.", Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnSaveMeal.isEnabled = false
        binding.btnSaveMeal.text = "Saving..."
        lifecycleScope.launch {
            val saved = repo.saveScannedMeal(mealType, currentResult, todayKey)
            if (isFinishing || isDestroyed) return@launch
            if (saved != null) {
                setResult(Activity.RESULT_OK)
                finish()
            } else {
                binding.btnSaveMeal.isEnabled = true
                binding.btnSaveMeal.text = "Save Meal"
                Toast.makeText(this@MealScannerActivity, "Unable to save meal for this date.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 1024 || bounds.outHeight / sampleSize > 1024) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val rotation = contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f

            if (rotation == 0f) {
                raw
            } else {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it != raw) raw.recycle()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFlashOn) {
            try {
                val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val id = cm.cameraIdList.firstOrNull()
                if (id != null) cm.setTorchMode(id, false)
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        const val EXTRA_DATE_KEY = "extra_date_key"
        const val EXTRA_MEAL_TYPE = "extra_meal_type"
    }
}
