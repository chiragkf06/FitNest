package com.example.fitnest.data

import com.example.fitnest.R
import com.example.fitnest.model.ExerciseDetail
import com.example.fitnest.model.UserProfile
import com.example.fitnest.model.WorkoutCategory
import java.util.Calendar

object WorkoutCatalog {

    val gymWorkouts = listOf(
        WorkoutCategory("1", "Chest & Triceps", "6 Exercises", R.drawable.ic_workout),
        WorkoutCategory("2", "Back & Biceps", "5 Exercises", R.drawable.ic_workout),
        WorkoutCategory("3", "Legs & Calves", "6 Exercises", R.drawable.ic_workout),
        WorkoutCategory("4", "Shoulders & Traps", "5 Exercises", R.drawable.ic_workout),
        WorkoutCategory("5", "Arms Blast", "6 Exercises", R.drawable.ic_workout),
        WorkoutCategory("6", "Core & Abs", "4 Exercises", R.drawable.ic_workout),
        WorkoutCategory("7", "Treadmill & Cardio", "5 Exercises • 30 mins", R.drawable.ic_directions_walk)
    )

    val homeWorkouts = listOf(
        WorkoutCategory("101", "Bodyweight Push-ups & Dips", "4 Exercises", R.drawable.ic_workout),
        WorkoutCategory("102", "Resistance Band Back & Pull", "5 Exercises", R.drawable.ic_workout),
        WorkoutCategory("103", "Bodyweight Squats & Lunges", "5 Exercises", R.drawable.ic_workout),
        WorkoutCategory("104", "Dumbbell Shoulder Press", "4 Exercises", R.drawable.ic_workout),
        WorkoutCategory("105", "Home Biceps & Triceps", "4 Exercises", R.drawable.ic_workout),
        WorkoutCategory("106", "Plank & Core Burner", "5 Exercises", R.drawable.ic_workout),
        WorkoutCategory("107", "Jumping Jacks & HIIT Cardio", "5 Exercises • 20 mins", R.drawable.ic_directions_walk)
    )

    val myPlanWorkouts = listOf(
        WorkoutCategory("201", "Morning Energy Routine", "15 mins", R.drawable.ic_workout),
        WorkoutCategory("202", "High Intensity Fat Burn", "25 mins", R.drawable.ic_directions_walk),
        WorkoutCategory("203", "Core & Stability Strength", "20 mins", R.drawable.ic_workout),
        WorkoutCategory("204", "Full Body Muscle Sculpt", "40 mins", R.drawable.ic_workout),
        WorkoutCategory("205", "Flexibility & Active Recovery", "15 mins", R.drawable.ic_directions_walk)
    )

    private val detailsByCategory: Map<String, ExerciseDetail> = mapOf(
        "Chest & Triceps" to ExerciseDetail(
            id = "chest_triceps",
            categoryName = "Chest & Triceps",
            title = "Chest & Triceps",
            muscleTag = "CHEST • TRICEPS",
            typeTag = "COMPOUND",
            sets = "4",
            reps = "8-12",
            restSeconds = 90,
            caloriesBurned = 320,
            xpReward = 60,
            instructions = listOf(
                "Lie flat on your back on a bench. Grip the barbell slightly wider than shoulder-width apart.",
                "Brace your core and lift the bar off the rack, holding it steady directly over your mid-chest.",
                "Inhale and slowly lower the bar under control until it lightly touches your lower chest.",
                "Exhale powerfully as you press the barbell back up, then finish with triceps dips."
            ),
            imageRes = R.drawable.ex_bench_press
        ),
        "Back & Biceps" to ExerciseDetail(
            id = "back_biceps",
            categoryName = "Back & Biceps",
            title = "Back & Biceps",
            muscleTag = "BACK • BICEPS",
            typeTag = "PULL",
            sets = "4",
            reps = "10-12",
            restSeconds = 75,
            caloriesBurned = 290,
            xpReward = 55,
            instructions = listOf(
                "Sit firmly at the lat pulldown machine and grip the bar wider than shoulder width.",
                "Pull your shoulder blades down and back, driving your elbows toward your ribs.",
                "Pause for 1 second at your upper chest, then slowly extend arms back up with control.",
                "Follow up with barbell and hammer curls keeping elbows pinned at your sides."
            ),
            imageRes = R.drawable.ex_lat_pulldown
        ),
        "Legs & Calves" to ExerciseDetail(
            id = "legs_calves",
            categoryName = "Legs & Calves",
            title = "Legs & Calves",
            muscleTag = "QUADS • GLUTES",
            typeTag = "COMPOUND",
            sets = "4",
            reps = "8-10",
            restSeconds = 120,
            caloriesBurned = 380,
            xpReward = 70,
            instructions = listOf(
                "Set the barbell across your upper traps and stand with feet shoulder-width apart.",
                "Inhale deeply, brace your core, and sit your hips back and down until thighs are parallel.",
                "Keep your chest proud and knees tracking over your toes throughout the descent.",
                "Drive firmly through mid-foot to stand tall, then finish with standing calf raises."
            ),
            imageRes = R.drawable.ex_barbell_squat
        ),
        "Shoulders & Traps" to ExerciseDetail(
            id = "shoulders_traps",
            categoryName = "Shoulders & Traps",
            title = "Shoulders & Traps",
            muscleTag = "DELTS • TRAPS",
            typeTag = "STRENGTH",
            sets = "4",
            reps = "10-12",
            restSeconds = 75,
            caloriesBurned = 260,
            xpReward = 50,
            instructions = listOf(
                "Stand tall holding a barbell or dumbbells at shoulder height with core engaged.",
                "Press the weight overhead without arching your lower back until arms lock out smoothly.",
                "Lower back down to collarbone level in a controlled 2-second tempo.",
                "Follow with lateral raises, face pulls, and shrugs for full shoulder development."
            ),
            imageRes = R.drawable.ex_overhead_press
        ),
        "Arms Blast" to ExerciseDetail(
            id = "arms_blast",
            categoryName = "Arms Blast",
            title = "Arms Blast",
            muscleTag = "BICEPS • TRICEPS",
            typeTag = "ISOLATION",
            sets = "3",
            reps = "12-15",
            restSeconds = 60,
            caloriesBurned = 220,
            xpReward = 45,
            instructions = listOf(
                "Grip the EZ-bar with palms facing upward and stand upright with tight glutes and abs.",
                "Curl the weight upward squeezing the biceps hard at the top without swinging your torso.",
                "Lower slowly for 3 seconds to maximize muscle tension.",
                "Alternate with skull crushers, overhead extensions, and rope pushdowns."
            ),
            imageRes = R.drawable.ex_barbell_curl
        ),
        "Core & Abs" to ExerciseDetail(
            id = "core_abs",
            categoryName = "Core & Abs",
            title = "Core & Abs",
            muscleTag = "ABS • OBLIQUES",
            typeTag = "CORE",
            sets = "3",
            reps = "15-20",
            restSeconds = 45,
            caloriesBurned = 190,
            xpReward = 40,
            instructions = listOf(
                "Hang from a pull-up bar with straight arms and depress your shoulders.",
                "Posteriorly tilt your pelvis and lift your legs smoothly toward chest height.",
                "Lower your legs slowly without swinging for momentum.",
                "Finish with cable crunches, crossover crunches, and forearm planks."
            ),
            imageRes = R.drawable.ex_hanging_leg_raise
        ),
        "Treadmill & Cardio" to ExerciseDetail(
            id = "treadmill_cardio",
            categoryName = "Treadmill & Cardio",
            title = "Treadmill & Cardio",
            muscleTag = "CARDIO • STAMINA",
            typeTag = "ENDURANCE",
            sets = "5",
            reps = "30 mins",
            restSeconds = 45,
            caloriesBurned = 340,
            xpReward = 60,
            instructions = listOf(
                "Warm up for 5 minutes at a brisk 5.5 km/h walk on a 2% incline.",
                "Raise your knees high during the high stepping drill to fire up hip flexors.",
                "Complete interval running and steep incline hill climbs with upright posture.",
                "Cool down for 5 minutes at an easy pace and perform gentle stretches."
            ),
            imageRes = R.drawable.ex_treadmill_run
        ),
        "Bodyweight Push-ups & Dips" to ExerciseDetail(
            id = "home_pushups",
            categoryName = "Bodyweight Push-ups & Dips",
            title = "Bodyweight Push-ups & Dips",
            muscleTag = "CHEST • TRICEPS",
            typeTag = "BODYWEIGHT",
            sets = "4",
            reps = "12-15",
            restSeconds = 60,
            caloriesBurned = 240,
            xpReward = 50,
            instructions = listOf(
                "Place hands slightly wider than shoulder-width in a rigid plank position.",
                "Lower your chest smoothly toward the floor keeping elbows tucked at a 45-degree angle.",
                "Press powerfully back up to full lockout without letting your hips sag.",
                "Progress through decline, diamond push-ups, and chair dips."
            ),
            imageRes = R.drawable.ex_pushup
        ),
        "Resistance Band Back & Pull" to ExerciseDetail(
            id = "home_band_back",
            categoryName = "Resistance Band Back & Pull",
            title = "Resistance Band Back & Pull",
            muscleTag = "BACK • REAR DELTS",
            typeTag = "RESISTANCE",
            sets = "4",
            reps = "12-15",
            restSeconds = 60,
            caloriesBurned = 230,
            xpReward = 50,
            instructions = listOf(
                "Anchor your resistance band securely overhead or around a sturdy pole.",
                "Lead every pull with your elbows and squeeze your shoulder blades together.",
                "Control the return phase slowly so tension remains on your lats and rhomboids.",
                "Finish with bodyweight Superman extensions to strengthen the lower back."
            ),
            imageRes = R.drawable.ex_lat_pulldown
        ),
        "Bodyweight Squats & Lunges" to ExerciseDetail(
            id = "home_squats",
            categoryName = "Bodyweight Squats & Lunges",
            title = "Bodyweight Squats & Lunges",
            muscleTag = "LEGS • GLUTES",
            typeTag = "BODYWEIGHT",
            sets = "4",
            reps = "15",
            restSeconds = 60,
            caloriesBurned = 290,
            xpReward = 55,
            instructions = listOf(
                "Stand with feet shoulder-width apart and drop into a deep controlled squat.",
                "Drive upward explosively during jump squats and land softly on mid-foot.",
                "Transition into walking lunges, keeping your front knee stacked over the ankle.",
                "Finish with glute bridges and calf raises for balanced lower-body strength."
            ),
            imageRes = R.drawable.ex_air_squat
        ),
        "Dumbbell Shoulder Press" to ExerciseDetail(
            id = "home_shoulders",
            categoryName = "Dumbbell Shoulder Press",
            title = "Dumbbell Shoulder Press",
            muscleTag = "SHOULDERS • DELTS",
            typeTag = "STRENGTH",
            sets = "4",
            reps = "10-12",
            restSeconds = 60,
            caloriesBurned = 220,
            xpReward = 45,
            instructions = listOf(
                "Sit or stand tall with dumbbells held at ear level and core braced tightly.",
                "Press both dumbbells overhead smoothly without flaring your ribs.",
                "Lower slowly to the starting position and move into lateral and front raises.",
                "Finish with pike push-ups for an extra bodyweight shoulder burn."
            ),
            imageRes = R.drawable.ex_overhead_press
        ),
        "Home Biceps & Triceps" to ExerciseDetail(
            id = "home_arms",
            categoryName = "Home Biceps & Triceps",
            title = "Home Biceps & Triceps",
            muscleTag = "BICEPS • TRICEPS",
            typeTag = "STRENGTH",
            sets = "4",
            reps = "12",
            restSeconds = 60,
            caloriesBurned = 200,
            xpReward = 45,
            instructions = listOf(
                "Keep your upper arms pinned tightly to your ribs during biceps curls.",
                "Squeeze the peak contraction for 1 second before lowering with control.",
                "Switch to overhead triceps extensions and bench dips to balance the arms.",
                "Maintain steady breathing and rest 60 seconds between sets."
            ),
            imageRes = R.drawable.ex_barbell_curl
        ),
        "Plank & Core Burner" to ExerciseDetail(
            id = "home_core_burner",
            categoryName = "Plank & Core Burner",
            title = "Plank & Core Burner",
            muscleTag = "ABS • CORE",
            typeTag = "CORE",
            sets = "3",
            reps = "14-26",
            restSeconds = 40,
            caloriesBurned = 210,
            xpReward = 45,
            instructions = listOf(
                "Brace your entire midsection as if preparing for a light punch.",
                "Keep your lower back flat during planks and mountain climbers.",
                "Exhale forcefully as you crunch up during crossover and cross-arm crunches.",
                "Move smoothly without pulling on your neck."
            ),
            imageRes = R.drawable.ex_plank
        ),
        "Jumping Jacks & HIIT Cardio" to ExerciseDetail(
            id = "home_hiit_cardio",
            categoryName = "Jumping Jacks & HIIT Cardio",
            title = "Jumping Jacks & HIIT Cardio",
            muscleTag = "CARDIO • FULL BODY",
            typeTag = "HIIT",
            sets = "3",
            reps = "30-40s",
            restSeconds = 30,
            caloriesBurned = 310,
            xpReward = 55,
            instructions = listOf(
                "Stay light on the balls of your feet during high stepping and jumping jacks.",
                "Keep your hands directly beneath your shoulders in mountain climbers.",
                "Maintain crisp form during burpees and jump squats rather than rushing.",
                "Use the 30-second rest periods for controlled nasal breathing."
            ),
            imageRes = R.drawable.ex_jumping_jacks
        ),
        "Morning Energy Routine" to ExerciseDetail(
            id = "plan_morning_energy",
            categoryName = "Morning Energy Routine",
            title = "Morning Energy Routine",
            muscleTag = "FULL BODY • MOBILITY",
            typeTag = "WARMUP",
            sets = "2",
            reps = "12-15",
            restSeconds = 30,
            caloriesBurned = 140,
            xpReward = 35,
            instructions = listOf(
                "Start with light jumping jacks to elevate your heart rate.",
                "Move through controlled bodyweight squats with full range of motion.",
                "Keep your core engaged during incline or standard push-ups.",
                "Finish with a steady forearm plank to wake up your core."
            ),
            imageRes = R.drawable.ex_jumping_jacks
        ),
        "High Intensity Fat Burn" to ExerciseDetail(
            id = "plan_hiit_fat_burn",
            categoryName = "High Intensity Fat Burn",
            title = "High Intensity Fat Burn",
            muscleTag = "CARDIO • HIIT",
            typeTag = "FAT BURN",
            sets = "3",
            reps = "30-45s",
            restSeconds = 25,
            caloriesBurned = 290,
            xpReward = 50,
            instructions = listOf(
                "Work at high effort during each 30–45 second interval.",
                "Keep landings soft during burpees and jump squats.",
                "Drive knees fast in mountain climbers while keeping hips level.",
                "Use rest intervals for deep nasal breathing."
            ),
            imageRes = R.drawable.ex_burpees
        ),
        "Core & Stability Strength" to ExerciseDetail(
            id = "plan_core_stability",
            categoryName = "Core & Stability Strength",
            title = "Core & Stability Strength",
            muscleTag = "CORE • ABS",
            typeTag = "STABILITY",
            sets = "3",
            reps = "30-45s",
            restSeconds = 30,
            caloriesBurned = 175,
            xpReward = 40,
            instructions = listOf(
                "Brace your abs and squeeze glutes in every plank variation.",
                "Avoid pulling on your neck during bicycle crunches.",
                "Control both the lifting and lowering phases of leg raises.",
                "Keep your lower back pressed gently toward the floor."
            ),
            imageRes = R.drawable.ex_plank
        ),
        "Full Body Muscle Sculpt" to ExerciseDetail(
            id = "plan_full_body_sculpt",
            categoryName = "Full Body Muscle Sculpt",
            title = "Full Body Muscle Sculpt",
            muscleTag = "FULL BODY • STRENGTH",
            typeTag = "HYPERTROPHY",
            sets = "3",
            reps = "10-12",
            restSeconds = 60,
            caloriesBurned = 260,
            xpReward = 55,
            instructions = listOf(
                "Control the eccentric lowering phase for 2 seconds on each rep.",
                "Keep your spine neutral during squats and lunges.",
                "Full lockout and controlled tempo on push-ups and dips.",
                "Rest 60 seconds between sets to maintain crisp form."
            ),
            imageRes = R.drawable.ex_air_squat
        ),
        "Flexibility & Active Recovery" to ExerciseDetail(
            id = "plan_flexibility_recovery",
            categoryName = "Flexibility & Active Recovery",
            title = "Flexibility & Active Recovery",
            muscleTag = "MOBILITY • RECOVERY",
            typeTag = "RECOVERY",
            sets = "2",
            reps = "30-45s",
            restSeconds = 20,
            caloriesBurned = 95,
            xpReward = 30,
            instructions = listOf(
                "Move slowly and breathe deeply into every stretch.",
                "Never force a joint past comfortable range of motion.",
                "Hold isometric positions smoothly without holding your breath.",
                "Focus on hip flexors, hamstrings, shoulders, and thoracic spine."
            ),
            imageRes = R.drawable.ex_plank
        )
    )

    private val exercisesByCategory: Map<String, List<ExerciseDetail>> = mapOf(
        "Chest & Triceps" to listOf(
            ex(
                id = "ct_bench_press",
                category = "Chest & Triceps",
                title = "Barbell Bench Press",
                muscle = "CHEST • ANTERIOR DELTS",
                type = "COMPOUND",
                sets = "4",
                reps = "8-12",
                metric = "4 sets × 8-12",
                rest = 90,
                kcal = 90,
                image = R.drawable.ex_bench_press,
                steps = listOf(
                    "Lie flat on the bench with feet planted firmly and grip the bar slightly wider than shoulder width.",
                    "Retract your shoulder blades into the bench and unrack the bar directly over mid-chest.",
                    "Lower the bar under a 2-second count until it lightly touches your lower sternum.",
                    "Drive the bar back up powerfully while exhaling and keeping your wrists stacked."
                )
            ),
            ex(
                id = "ct_incline_press",
                category = "Chest & Triceps",
                title = "Incline Dumbbell Press",
                muscle = "UPPER CHEST",
                type = "COMPOUND",
                sets = "3",
                reps = "10-12",
                metric = "3 sets × 10-12",
                rest = 75,
                kcal = 70,
                image = R.drawable.ex_incline_press,
                steps = listOf(
                    "Set the bench to a 30–45° incline and sit back holding dumbbells at shoulder level.",
                    "Press both dumbbells upward until your arms are nearly straight over your upper chest.",
                    "Lower the dumbbells slowly to the sides of your upper chest to feel a full stretch.",
                    "Keep your elbows at roughly a 45-degree angle rather than flaring straight out."
                )
            ),
            ex(
                id = "ct_cable_fly",
                category = "Chest & Triceps",
                title = "Cable Chest Fly",
                muscle = "INNER CHEST",
                type = "ISOLATION",
                sets = "3",
                reps = "12-15",
                metric = "3 sets × 12-15",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_cable_fly,
                steps = listOf(
                    "Set both cable pulleys to chest height, grab the handles, and step forward into a split stance.",
                    "Keep a slight soft bend in your elbows and sweep your arms together in a wide arc.",
                    "Squeeze your chest hard for 1 second when your hands meet in front of your sternum.",
                    "Open your arms slowly back to the stretch position with full control."
                )
            ),
            ex(
                id = "ct_pushups",
                category = "Chest & Triceps",
                title = "Chest Push-ups",
                muscle = "CHEST • CORE",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "15",
                metric = "3 sets × 15",
                rest = 45,
                kcal = 40,
                image = R.drawable.ex_pushup,
                steps = listOf(
                    "Set hands just outside shoulder width in a tight plank from head to heels.",
                    "Lower your chest smoothly until it hovers just above the mat.",
                    "Keep elbows angled 45 degrees back and brace your glutes and core.",
                    "Press evenly through your palms back to full arm extension."
                )
            ),
            ex(
                id = "ct_triceps_pushdown",
                category = "Chest & Triceps",
                title = "Triceps Rope Pushdown",
                muscle = "TRICEPS",
                type = "ISOLATION",
                sets = "4",
                reps = "12-15",
                metric = "4 sets × 12-15",
                rest = 60,
                kcal = 40,
                image = R.drawable.ex_triceps_pushdown,
                steps = listOf(
                    "Stand upright at a high pulley holding the rope attachment with elbows tucked to your ribs.",
                    "Push the rope downward and split the ends outward at the bottom to lock out your triceps.",
                    "Hold the squeeze for 1 second without letting your shoulders roll forward.",
                    "Allow the rope to rise slowly until forearms reach parallel with the floor."
                )
            ),
            ex(
                id = "ct_triceps_dips",
                category = "Chest & Triceps",
                title = "Bench Triceps Dips",
                muscle = "TRICEPS • LOWER CHEST",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "10-12",
                metric = "3 sets × 10-12",
                rest = 60,
                kcal = 35,
                image = R.drawable.ex_triceps_dips,
                steps = listOf(
                    "Place your hands shoulder-width apart on the edge of a sturdy bench behind you.",
                    "Walk your feet forward and lower your hips straight down until elbows bend to 90 degrees.",
                    "Keep your back close to the bench so your triceps bear the load.",
                    "Press firmly through your palms to return to the top without locking elbows aggressively."
                )
            )
        ),

        "Back & Biceps" to listOf(
            ex(
                id = "bb_lat_pulldown",
                category = "Back & Biceps",
                title = "Wide-Grip Lat Pulldown",
                muscle = "LATS • UPPER BACK",
                type = "COMPOUND",
                sets = "4",
                reps = "10-12",
                metric = "4 sets × 10-12",
                rest = 75,
                kcal = 75,
                image = R.drawable.ex_lat_pulldown,
                steps = listOf(
                    "Lock your thighs under the pad and grip the bar slightly wider than shoulder width.",
                    "Depress your shoulder blades and pull the bar smoothly toward your upper collarbone.",
                    "Pause briefly at the bottom while squeezing your lats.",
                    "Extend your arms back up under a controlled 2-second tempo."
                )
            ),
            ex(
                id = "bb_seated_row",
                category = "Back & Biceps",
                title = "Seated Cable Row",
                muscle = "MID BACK • RHOMBOIDS",
                type = "COMPOUND",
                sets = "4",
                reps = "10-12",
                metric = "4 sets × 10-12",
                rest = 75,
                kcal = 70,
                image = R.drawable.ex_seated_row,
                steps = listOf(
                    "Sit tall with feet braced on the platform and knees slightly bent.",
                    "Pull the handle smoothly toward your lower abdomen while driving elbows straight back.",
                    "Pinch your shoulder blades together without swinging your torso backward.",
                    "Extend forward slowly while keeping your spine neutral."
                )
            ),
            ex(
                id = "bb_dumbbell_row",
                category = "Back & Biceps",
                title = "One-Arm Dumbbell Row",
                muscle = "LATS • CORE",
                type = "UNILATERAL",
                sets = "3",
                reps = "10 each",
                metric = "3 sets × 10 each",
                rest = 60,
                kcal = 55,
                image = R.drawable.ex_dumbbell_row,
                steps = listOf(
                    "Brace one knee and same-side hand on a flat bench with your torso parallel to the floor.",
                    "Pull the dumbbell upward in an arc toward your hip pocket.",
                    "Pause at the top keeping your shoulder away from your ear.",
                    "Lower the dumbbell slowly to a full stretch before starting the next rep."
                )
            ),
            ex(
                id = "bb_barbell_curl",
                category = "Back & Biceps",
                title = "Standing Barbell Curl",
                muscle = "BICEPS",
                type = "ISOLATION",
                sets = "3",
                reps = "10-12",
                metric = "3 sets × 10-12",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_barbell_curl,
                steps = listOf(
                    "Stand upright gripping the barbell at shoulder width with palms facing up.",
                    "Pin your elbows to your sides and curl the bar smoothly toward chest height.",
                    "Squeeze your biceps at the top without leaning backward.",
                    "Lower the bar in a slow 3-second negative to full extension."
                )
            ),
            ex(
                id = "bb_hammer_curl",
                category = "Back & Biceps",
                title = "Hammer Dumbbell Curl",
                muscle = "BICEPS • BRACHIALIS",
                type = "ISOLATION",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_hammer_curl,
                steps = listOf(
                    "Hold dumbbells at your sides with palms facing inward (neutral grip).",
                    "Curl both dumbbells up smoothly while keeping wrists straight.",
                    "Pause briefly near shoulder height to engage the forearms and brachialis.",
                    "Lower under control without swinging."
                )
            )
        ),

        "Legs & Calves" to listOf(
            ex(
                id = "lc_barbell_squat",
                category = "Legs & Calves",
                title = "Barbell Back Squat",
                muscle = "QUADS • GLUTES",
                type = "COMPOUND",
                sets = "4",
                reps = "8-10",
                metric = "4 sets × 8-10",
                rest = 120,
                kcal = 110,
                image = R.drawable.ex_barbell_squat,
                steps = listOf(
                    "Position the barbell across your upper traps and stand with feet shoulder-width apart.",
                    "Brace your core, inhale deeply, and sit hips back and down until thighs are parallel.",
                    "Keep your chest proud and knees tracking over your second and third toes.",
                    "Drive evenly through mid-foot to stand back up tall."
                )
            ),
            ex(
                id = "lc_leg_press",
                category = "Legs & Calves",
                title = "Leg Press Machine",
                muscle = "QUADS • GLUTES",
                type = "COMPOUND",
                sets = "4",
                reps = "10-12",
                metric = "4 sets × 10-12",
                rest = 90,
                kcal = 80,
                image = R.drawable.ex_leg_press,
                steps = listOf(
                    "Sit firmly against the backrest and place feet shoulder-width apart on the sled.",
                    "Unlock the safety catches and lower the platform until knees reach a 90-degree angle.",
                    "Keep your lower back pressed flat against the pad throughout the movement.",
                    "Press the sled back up smoothly without locking your knees out harshly."
                )
            ),
            ex(
                id = "lc_lunges",
                category = "Legs & Calves",
                title = "Walking Dumbbell Lunges",
                muscle = "QUADS • GLUTES",
                type = "UNILATERAL",
                sets = "3",
                reps = "12 each",
                metric = "3 sets × 12 each",
                rest = 75,
                kcal = 65,
                image = R.drawable.ex_lunges,
                steps = listOf(
                    "Hold dumbbells at your sides and step forward into a long controlled stride.",
                    "Lower your back knee toward the floor while keeping your front shin vertical.",
                    "Push through your front heel to bring your trailing leg forward into the next step.",
                    "Keep your torso upright and core tight throughout."
                )
            ),
            ex(
                id = "lc_leg_curl",
                category = "Legs & Calves",
                title = "Lying Leg Curl",
                muscle = "HAMSTRINGS",
                type = "ISOLATION",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_leg_curl,
                steps = listOf(
                    "Lie face down on the leg curl bench with the roller pad resting just above your heels.",
                    "Curl your heels smoothly toward your glutes while keeping hips pressed into the pad.",
                    "Squeeze your hamstrings at the peak for 1 second.",
                    "Lower the pad slowly back to nearly straight legs."
                )
            ),
            ex(
                id = "lc_leg_extension",
                category = "Legs & Calves",
                title = "Seated Leg Extension",
                muscle = "QUADRICEPS",
                type = "ISOLATION",
                sets = "3",
                reps = "12-15",
                metric = "3 sets × 12-15",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_leg_extension,
                steps = listOf(
                    "Adjust the backrest so your knees align with the machine's pivot point.",
                    "Hook your shins behind the ankle pad and grip the side handles.",
                    "Extend your legs upward until fully straight and squeeze your quads for 1 second.",
                    "Lower the weight slowly without letting plates slam."
                )
            ),
            ex(
                id = "lc_calf_raise",
                category = "Legs & Calves",
                title = "Standing Calf Raises",
                muscle = "CALVES",
                type = "ISOLATION",
                sets = "4",
                reps = "15-20",
                metric = "4 sets × 15-20",
                rest = 45,
                kcal = 35,
                image = R.drawable.ex_calf_raise,
                steps = listOf(
                    "Stand with the balls of your feet on a raised step or calf block holding dumbbells.",
                    "Lower your heels gently below the block to get a deep calf stretch.",
                    "Press up as high as possible onto your tiptoes and hold for 1 second.",
                    "Lower under slow control without bouncing."
                )
            )
        ),

        "Shoulders & Traps" to listOf(
            ex(
                id = "st_overhead_press",
                category = "Shoulders & Traps",
                title = "Overhead Barbell Press",
                muscle = "FRONT & SIDE DELTS",
                type = "COMPOUND",
                sets = "4",
                reps = "8-10",
                metric = "4 sets × 8-10",
                rest = 90,
                kcal = 75,
                image = R.drawable.ex_overhead_press,
                steps = listOf(
                    "Hold the barbell at collarbone height with hands just outside shoulder width.",
                    "Brace your glutes and abs and press the bar straight overhead.",
                    "Lock out smoothly with biceps aligned next to your ears.",
                    "Lower back to your upper chest in a controlled 2-second descent."
                )
            ),
            ex(
                id = "st_lateral_raise",
                category = "Shoulders & Traps",
                title = "Dumbbell Lateral Raises",
                muscle = "SIDE DELTS",
                type = "ISOLATION",
                sets = "4",
                reps = "12-15",
                metric = "4 sets × 12-15",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_lateral_raise,
                steps = listOf(
                    "Stand holding light dumbbells at your sides with a slight bend in your elbows.",
                    "Raise your arms out to the sides until parallel with the floor, leading with your elbows.",
                    "Pause briefly at shoulder height without shrugging your traps.",
                    "Lower the weights smoothly back down to your thighs."
                )
            ),
            ex(
                id = "st_front_raise",
                category = "Shoulders & Traps",
                title = "Dumbbell Front Raises",
                muscle = "FRONT DELTS",
                type = "ISOLATION",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_front_raise,
                steps = listOf(
                    "Stand tall with dumbbells resting in front of your thighs, palms facing you.",
                    "Lift the dumbbells straight forward up to eye/shoulder height with straight arms.",
                    "Keep your torso completely still with no backward lean.",
                    "Lower smoothly back down under control."
                )
            ),
            ex(
                id = "st_face_pull",
                category = "Shoulders & Traps",
                title = "Cable Face Pulls",
                muscle = "REAR DELTS • UPPER BACK",
                type = "POSTURE",
                sets = "3",
                reps = "15",
                metric = "3 sets × 15",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_face_pull,
                steps = listOf(
                    "Set a cable rope at upper-chest height and grab both ends with thumbs pointing back.",
                    "Pull the rope straight toward your forehead while flaring elbows wide and high.",
                    "Squeeze your rear delts and mid-back at peak contraction.",
                    "Extend arms fully forward under control."
                )
            ),
            ex(
                id = "st_shrugs",
                category = "Shoulders & Traps",
                title = "Dumbbell Shrugs",
                muscle = "UPPER TRAPS",
                type = "ISOLATION",
                sets = "4",
                reps = "12-15",
                metric = "4 sets × 12-15",
                rest = 60,
                kcal = 50,
                image = R.drawable.ex_shrugs,
                steps = listOf(
                    "Hold heavy dumbbells at your sides with arms completely straight.",
                    "Elevate your shoulders straight upward toward your ears without rolling them.",
                    "Hold the top squeeze for 1 full second.",
                    "Lower your shoulders all the way down to stretch the traps."
                )
            )
        ),

        "Arms Blast" to listOf(
            ex(
                id = "ab_ez_curl",
                category = "Arms Blast",
                title = "EZ-Bar Biceps Curl",
                muscle = "BICEPS",
                type = "ISOLATION",
                sets = "4",
                reps = "10-12",
                metric = "4 sets × 10-12",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_barbell_curl,
                steps = listOf(
                    "Grip the EZ-bar on the angled outer grips with palms angled upward.",
                    "Keep elbows pinned at your sides and curl the bar up to upper chest level.",
                    "Squeeze the biceps tightly for 1 second at the top.",
                    "Lower slowly for 3 seconds without swinging."
                )
            ),
            ex(
                id = "ab_incline_curl",
                category = "Arms Blast",
                title = "Incline Dumbbell Curl",
                muscle = "BICEPS LONG HEAD",
                type = "ISOLATION",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 35,
                image = R.drawable.ex_incline_curl,
                steps = listOf(
                    "Recline on a 45° incline bench and let both arms hang straight down behind your torso.",
                    "Curl the dumbbells upward keeping your upper arms vertical.",
                    "Rotate palms up as you curl and squeeze at the top.",
                    "Lower slowly to feel a deep stretch across the biceps."
                )
            ),
            ex(
                id = "ab_concentration_curl",
                category = "Arms Blast",
                title = "Concentration Curl",
                muscle = "BICEPS PEAK",
                type = "ISOLATION",
                sets = "3",
                reps = "12 each",
                metric = "3 sets × 12 each",
                rest = 45,
                kcal = 35,
                image = R.drawable.ex_concentration_curl,
                steps = listOf(
                    "Sit on the edge of a bench and brace the back of your upper arm against your inner thigh.",
                    "Curl the dumbbell smoothly toward your shoulder without moving your upper arm.",
                    "Hold the peak squeeze for 1 second.",
                    "Lower all the way down under control before switching arms."
                )
            ),
            ex(
                id = "ab_skull_crushers",
                category = "Arms Blast",
                title = "EZ-Bar Skull Crushers",
                muscle = "TRICEPS",
                type = "ISOLATION",
                sets = "4",
                reps = "10-12",
                metric = "4 sets × 10-12",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_skull_crusher,
                steps = listOf(
                    "Lie flat on a bench holding the EZ-bar straight over your shoulders.",
                    "Keep upper arms stationary and bend elbows to lower the bar just behind your forehead.",
                    "Feel a strong stretch along the back of your arms.",
                    "Extend your elbows forcefully back to the starting lockout."
                )
            ),
            ex(
                id = "ab_overhead_ext",
                category = "Arms Blast",
                title = "Overhead Triceps Extension",
                muscle = "TRICEPS LONG HEAD",
                type = "ISOLATION",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 30,
                image = R.drawable.ex_overhead_extension,
                steps = listOf(
                    "Stand or sit tall holding a dumbbell overhead with both hands cupping the top plate.",
                    "Keep elbows pointing forward and bend them to lower the weight behind your head.",
                    "Pause at the full stretch position.",
                    "Press the dumbbell straight back up by extending your elbows."
                )
            ),
            ex(
                id = "ab_rope_pushdown",
                category = "Arms Blast",
                title = "Rope Triceps Pushdown",
                muscle = "TRICEPS LATERAL HEAD",
                type = "ISOLATION",
                sets = "3",
                reps = "15",
                metric = "3 sets × 15",
                rest = 45,
                kcal = 30,
                image = R.drawable.ex_triceps_pushdown,
                steps = listOf(
                    "Hold the cable rope with elbows pinned tightly at your sides.",
                    "Push the rope downward and pull the handles apart at full lockout.",
                    "Keep your chest upright and core braced.",
                    "Return smoothly to 90 degrees of elbow bend."
                )
            )
        ),

        "Core & Abs" to listOf(
            ex(
                id = "ca_hanging_leg_raise",
                category = "Core & Abs",
                title = "Hanging Leg Raises",
                muscle = "LOWER ABS",
                type = "CORE",
                sets = "3",
                reps = "12-15",
                metric = "3 sets × 12-15",
                rest = 60,
                kcal = 55,
                image = R.drawable.ex_hanging_leg_raise,
                steps = listOf(
                    "Hang from an overhead pull-up bar with straight arms and engaged shoulders.",
                    "Tilt your pelvis upward and lift your legs until parallel to the floor.",
                    "Pause briefly at the top without using momentum.",
                    "Lower your legs slowly back down without swinging."
                )
            ),
            ex(
                id = "ca_cable_crunch",
                category = "Core & Abs",
                title = "Cable Rope Crunch",
                muscle = "UPPER ABS",
                type = "CORE",
                sets = "3",
                reps = "15",
                metric = "3 sets × 15",
                rest = 45,
                kcal = 50,
                image = R.drawable.ex_cable_crunch,
                steps = listOf(
                    "Kneel in front of a high cable pulley holding the rope handles beside your temples.",
                    "Flex your spine downward, curling your ribs toward your pelvis.",
                    "Keep your hips stationary and exhale sharply at the bottom crunch.",
                    "Return upward smoothly while maintaining tension on your abs."
                )
            ),
            ex(
                id = "ca_crossover_crunch",
                category = "Core & Abs",
                title = "Crossover Crunch",
                muscle = "OBLIQUES • ABS",
                type = "CORE",
                sets = "3",
                reps = "16",
                metric = "3 sets × 16",
                rest = 45,
                kcal = 45,
                image = R.drawable.ex_crossover_crunch,
                steps = listOf(
                    "Lie on a mat with knees bent and fingertips lightly behind your ears.",
                    "Curl up and rotate your shoulder diagonally toward the opposite knee.",
                    "Pause briefly at peak rotation and squeeze your obliques.",
                    "Lower smoothly and alternate sides evenly."
                )
            ),
            ex(
                id = "ca_plank",
                category = "Core & Abs",
                title = "Forearm Plank",
                muscle = "DEEP CORE",
                type = "ISOMETRIC",
                sets = "3",
                reps = "00:45",
                metric = "3 × 00:45",
                rest = 45,
                kcal = 40,
                image = R.drawable.ex_plank,
                steps = listOf(
                    "Rest on your forearms with elbows directly below shoulders and toes tucked.",
                    "Form a straight rigid line from head to heels by squeezing glutes and abs.",
                    "Avoid letting your hips sag toward the mat or pike upward.",
                    "Breathe steadily for the entire 45-second hold."
                )
            )
        ),

        "Treadmill & Cardio" to listOf(
            ex(
                id = "tc_warmup_walk",
                category = "Treadmill & Cardio",
                title = "Brisk Warm-Up Walk",
                muscle = "CARDIO • WARM-UP",
                type = "ENDURANCE",
                sets = "1",
                reps = "05:00",
                metric = "05:00 • 2% Incline",
                rest = 30,
                kcal = 45,
                image = R.drawable.ex_treadmill_walk,
                steps = listOf(
                    "Step onto the treadmill at a comfortable 5.5 km/h pace with a 2% incline.",
                    "Keep your shoulders relaxed, chest upright, and swing arms naturally.",
                    "Focus on smooth heel-to-toe strides to warm up ankles and knees.",
                    "Breathe rhythmically through your nose and mouth."
                )
            ),
            ex(
                id = "tc_high_stepping",
                category = "Treadmill & Cardio",
                title = "High Stepping Drill",
                muscle = "CARDIO • HIP FLEXORS",
                type = "WARM-UP",
                sets = "3",
                reps = "00:40",
                metric = "3 × 00:40",
                rest = 20,
                kcal = 55,
                image = R.drawable.ex_high_stepping,
                steps = listOf(
                    "Stand tall beside the treadmill or on solid ground with feet hip-width apart.",
                    "Drive one knee up to waist height while pumping the opposite arm briskly.",
                    "Alternate legs rapidly while staying light on the balls of your feet.",
                    "Keep your torso upright and core engaged for 40 seconds."
                )
            ),
            ex(
                id = "tc_interval_run",
                category = "Treadmill & Cardio",
                title = "Interval Treadmill Run",
                muscle = "CARDIO • STAMINA",
                type = "INTERVALS",
                sets = "5",
                reps = "02:00",
                metric = "5 × 02:00",
                rest = 60,
                kcal = 120,
                image = R.drawable.ex_treadmill_run,
                steps = listOf(
                    "Increase speed to a challenging jog or run (9–12 km/h) for 2 minutes.",
                    "Land softly underneath your center of mass with quick cadence.",
                    "Drop speed to an easy walk for 60 seconds between intervals.",
                    "Keep eyes forward rather than looking down at the belt."
                )
            ),
            ex(
                id = "tc_incline_climb",
                category = "Treadmill & Cardio",
                title = "Incline Hill Climb",
                muscle = "GLUTES • CARDIO",
                type = "ENDURANCE",
                sets = "1",
                reps = "07:00",
                metric = "07:00 • 8% Incline",
                rest = 45,
                kcal = 85,
                image = R.drawable.ex_incline_walk,
                steps = listOf(
                    "Raise the treadmill incline to 8% at a steady 5.0–5.8 km/h walking speed.",
                    "Avoid holding onto the front console; pump your arms for balance.",
                    "Drive through your glutes and calves with each uphill step.",
                    "Maintain steady breathing for the full 7-minute climb."
                )
            ),
            ex(
                id = "tc_cooldown",
                category = "Treadmill & Cardio",
                title = "Cool-Down & Stretch",
                muscle = "RECOVERY • MOBILITY",
                type = "RECOVERY",
                sets = "1",
                reps = "05:00",
                metric = "05:00",
                rest = 30,
                kcal = 35,
                image = R.drawable.ex_stretching,
                steps = listOf(
                    "Lower incline to 0% and walk slowly for 3 minutes to bring heart rate down.",
                    "Step off safely and reach overhead for a full-body deep breath stretch.",
                    "Stretch calves, quads, and hamstrings gently for 20–30 seconds each.",
                    "Hydrate well to replenish fluids lost during cardio."
                )
            )
        ),

        // ==================== HOME WORKOUTS ====================

        "Bodyweight Push-ups & Dips" to listOf(
            ex(
                id = "hp_classic_pushup",
                category = "Bodyweight Push-ups & Dips",
                title = "Classic Push-ups",
                muscle = "CHEST • SHOULDERS",
                type = "BODYWEIGHT",
                sets = "4",
                reps = "15",
                metric = "4 sets × 15",
                rest = 60,
                kcal = 70,
                image = R.drawable.ex_pushup,
                steps = listOf(
                    "Start in a rigid plank with hands slightly wider than shoulder width.",
                    "Lower your chest toward the floor with elbows angled 45 degrees back.",
                    "Keep hips level without sagging or piking.",
                    "Press powerfully back up to full lockout."
                )
            ),
            ex(
                id = "hp_decline_pushup",
                category = "Bodyweight Push-ups & Dips",
                title = "Decline Push-ups",
                muscle = "UPPER CHEST • DELTS",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 60,
                image = R.drawable.ex_decline_pushup,
                steps = listOf(
                    "Elevate both feet on a sturdy chair, couch, or low step.",
                    "Place hands on the floor directly under your shoulders.",
                    "Lower your upper chest smoothly toward the floor.",
                    "Press back up keeping your core braced tightly."
                )
            ),
            ex(
                id = "hp_diamond_pushup",
                category = "Bodyweight Push-ups & Dips",
                title = "Diamond Push-ups",
                muscle = "TRICEPS • INNER CHEST",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "10-12",
                metric = "3 sets × 10-12",
                rest = 60,
                kcal = 55,
                image = R.drawable.ex_diamond_pushup,
                steps = listOf(
                    "Bring your hands together under your chest so thumbs and index fingers form a diamond.",
                    "Lower your chest smoothly toward your hands keeping elbows tucked close.",
                    "Pause briefly just above your hands.",
                    "Drive straight back up focusing on triceps extension."
                )
            ),
            ex(
                id = "hp_chair_dips",
                category = "Bodyweight Push-ups & Dips",
                title = "Chair Triceps Dips",
                muscle = "TRICEPS",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "12-15",
                metric = "3 sets × 12-15",
                rest = 60,
                kcal = 55,
                image = R.drawable.ex_triceps_dips,
                steps = listOf(
                    "Grip the front edge of a sturdy chair behind you with knees bent or legs extended.",
                    "Lower your hips down until your upper arms are parallel to the floor.",
                    "Keep your shoulders pressed down away from your ears.",
                    "Push cleanly back up through your palms."
                )
            )
        ),

        "Resistance Band Back & Pull" to listOf(
            ex(
                id = "rb_lat_pulldown",
                category = "Resistance Band Back & Pull",
                title = "Band Lat Pulldown",
                muscle = "LATS",
                type = "RESISTANCE",
                sets = "4",
                reps = "12-15",
                metric = "4 sets × 12-15",
                rest = 60,
                kcal = 50,
                image = R.drawable.ex_lat_pulldown,
                steps = listOf(
                    "Anchor a band overhead and kneel or sit with arms extended upward.",
                    "Pull the band handles down toward your upper chest, driving elbows to your ribs.",
                    "Hold the squeeze for 1 second.",
                    "Return upward smoothly maintaining band tension."
                )
            ),
            ex(
                id = "rb_seated_row",
                category = "Resistance Band Back & Pull",
                title = "Seated Band Row",
                muscle = "MID BACK",
                type = "RESISTANCE",
                sets = "4",
                reps = "12-15",
                metric = "4 sets × 12-15",
                rest = 60,
                kcal = 50,
                image = R.drawable.ex_seated_row,
                steps = listOf(
                    "Sit on the floor with legs extended and loop the resistance band around your feet.",
                    "Sit tall with straight spine and pull the band toward your waist.",
                    "Pinch your shoulder blades firmly together.",
                    "Extend arms back forward slowly."
                )
            ),
            ex(
                id = "rb_bent_row",
                category = "Resistance Band Back & Pull",
                title = "Bent-Over Band Row",
                muscle = "LATS • RHOMBOIDS",
                type = "RESISTANCE",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_dumbbell_row,
                steps = listOf(
                    "Stand on the center of the band and hinge forward at the hips with a flat back.",
                    "Row both ends of the band upward toward your hips.",
                    "Keep elbows close to your torso and squeeze your back.",
                    "Lower smoothly with control."
                )
            ),
            ex(
                id = "rb_face_pull",
                category = "Resistance Band Back & Pull",
                title = "Band Face Pulls",
                muscle = "REAR DELTS • POSTURE",
                type = "POSTURE",
                sets = "3",
                reps = "15",
                metric = "3 sets × 15",
                rest = 45,
                kcal = 40,
                image = R.drawable.ex_face_pull,
                steps = listOf(
                    "Anchor the band at chest height and hold it with thumbs pointing back.",
                    "Pull the band toward your forehead while keeping elbows lifted.",
                    "Squeeze your upper back and rear shoulders.",
                    "Return forward slowly."
                )
            ),
            ex(
                id = "rb_superman",
                category = "Resistance Band Back & Pull",
                title = "Superman Back Extensions",
                muscle = "LOWER BACK • GLUTES",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "15",
                metric = "3 sets × 15",
                rest = 45,
                kcal = 45,
                image = R.drawable.ex_superman,
                steps = listOf(
                    "Lie face down on a mat with arms extended straight overhead.",
                    "Simultaneously lift your chest, arms, and legs a few inches off the mat.",
                    "Hold the top squeeze for 2 seconds looking at the floor.",
                    "Lower gently back down and repeat."
                )
            )
        ),

        "Bodyweight Squats & Lunges" to listOf(
            ex(
                id = "hs_air_squat",
                category = "Bodyweight Squats & Lunges",
                title = "Bodyweight Air Squats",
                muscle = "QUADS • GLUTES",
                type = "BODYWEIGHT",
                sets = "4",
                reps = "15",
                metric = "4 sets × 15",
                rest = 60,
                kcal = 65,
                image = R.drawable.ex_air_squat,
                steps = listOf(
                    "Stand with feet shoulder-width apart and reach arms forward for balance.",
                    "Sit hips back and down until thighs are at least parallel to the floor.",
                    "Keep your heels flat and knees tracking over toes.",
                    "Drive up firmly through mid-foot to stand tall."
                )
            ),
            ex(
                id = "hs_jump_squat",
                category = "Bodyweight Squats & Lunges",
                title = "Explosive Jump Squats",
                muscle = "LEGS • POWER",
                type = "PLYOMETRIC",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 75,
                image = R.drawable.ex_jump_squat,
                steps = listOf(
                    "Drop smoothly into a quarter-to-half squat position.",
                    "Explode straight upward off the floor, swinging arms back.",
                    "Land softly on the balls of your feet and roll immediately into the next squat.",
                    "Keep chest lifted throughout."
                )
            ),
            ex(
                id = "hs_lunges",
                category = "Bodyweight Squats & Lunges",
                title = "Walking Lunges",
                muscle = "QUADS • GLUTES",
                type = "UNILATERAL",
                sets = "3",
                reps = "14 each",
                metric = "3 sets × 14 each",
                rest = 60,
                kcal = 60,
                image = R.drawable.ex_lunges,
                steps = listOf(
                    "Step forward into a balanced lunge until both knees bend to 90 degrees.",
                    "Keep your torso upright and front knee stacked over your ankle.",
                    "Push through the front heel to step smoothly into the next lunge.",
                    "Alternate legs evenly."
                )
            ),
            ex(
                id = "hs_glute_bridge",
                category = "Bodyweight Squats & Lunges",
                title = "Glute Bridges",
                muscle = "GLUTES • HAMSTRINGS",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "15",
                metric = "3 sets × 15",
                rest = 45,
                kcal = 50,
                image = R.drawable.ex_glute_bridge,
                steps = listOf(
                    "Lie on your back with knees bent and heels planted a few inches from your glutes.",
                    "Drive through your heels to lift hips until shoulders, hips, and knees align.",
                    "Squeeze glutes hard at the top for 2 seconds.",
                    "Lower hips gently without touching down completely until set ends."
                )
            ),
            ex(
                id = "hs_calf_raise",
                category = "Bodyweight Squats & Lunges",
                title = "Standing Calf Raises",
                muscle = "CALVES",
                type = "ISOLATION",
                sets = "3",
                reps = "20",
                metric = "3 sets × 20",
                rest = 45,
                kcal = 40,
                image = R.drawable.ex_calf_raise,
                steps = listOf(
                    "Stand on the edge of a step or flat floor with feet hip-width apart.",
                    "Rise high onto the balls of your feet squeezing your calves.",
                    "Pause for 1 second at the top.",
                    "Lower heels slowly under control."
                )
            )
        ),

        "Dumbbell Shoulder Press" to listOf(
            ex(
                id = "dsp_press",
                category = "Dumbbell Shoulder Press",
                title = "Seated Dumbbell Press",
                muscle = "DELTS • TRICEPS",
                type = "STRENGTH",
                sets = "4",
                reps = "10-12",
                metric = "4 sets × 10-12",
                rest = 60,
                kcal = 65,
                image = R.drawable.ex_overhead_press,
                steps = listOf(
                    "Sit tall holding dumbbells at shoulder level with palms facing forward.",
                    "Press both weights overhead smoothly without arching your lower back.",
                    "Pause at the top with arms extended.",
                    "Lower slowly back to ear level."
                )
            ),
            ex(
                id = "dsp_lateral",
                category = "Dumbbell Shoulder Press",
                title = "Lateral Raises",
                muscle = "SIDE DELTS",
                type = "ISOLATION",
                sets = "3",
                reps = "12-15",
                metric = "3 sets × 12-15",
                rest = 60,
                kcal = 50,
                image = R.drawable.ex_lateral_raise,
                steps = listOf(
                    "Stand with dumbbells at your sides and a slight elbow bend.",
                    "Lift arms out to the sides to shoulder height.",
                    "Keep shoulders relaxed down away from ears.",
                    "Lower slowly back to your sides."
                )
            ),
            ex(
                id = "dsp_front",
                category = "Dumbbell Shoulder Press",
                title = "Front Raises",
                muscle = "FRONT DELTS",
                type = "ISOLATION",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 45,
                kcal = 45,
                image = R.drawable.ex_front_raise,
                steps = listOf(
                    "Hold dumbbells in front of your thighs.",
                    "Raise arms forward to shoulder height with core tight.",
                    "Pause briefly without leaning back.",
                    "Lower slowly to the starting position."
                )
            ),
            ex(
                id = "dsp_pike",
                category = "Dumbbell Shoulder Press",
                title = "Pike Push-ups",
                muscle = "SHOULDERS • TRICEPS",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "10",
                metric = "3 sets × 10",
                rest = 60,
                kcal = 60,
                image = R.drawable.ex_pike_pushup,
                steps = listOf(
                    "Start in an inverted V downward-dog position with hips high.",
                    "Bend your elbows to lower the crown of your head toward the mat between your hands.",
                    "Keep your hips lifted throughout the descent.",
                    "Press strongly back up to straight arms."
                )
            )
        ),

        "Home Biceps & Triceps" to listOf(
            ex(
                id = "ha_alt_curl",
                category = "Home Biceps & Triceps",
                title = "Alternating Dumbbell Curls",
                muscle = "BICEPS",
                type = "ISOLATION",
                sets = "4",
                reps = "12",
                metric = "4 sets × 12",
                rest = 60,
                kcal = 55,
                image = R.drawable.ex_barbell_curl,
                steps = listOf(
                    "Stand upright holding dumbbells at your sides.",
                    "Curl the weights upward while keeping elbows pinned against your ribs.",
                    "Squeeze the biceps hard at the top.",
                    "Lower slowly for 2–3 seconds."
                )
            ),
            ex(
                id = "ha_hammer_curl",
                category = "Home Biceps & Triceps",
                title = "Hammer Curls",
                muscle = "BICEPS • FOREARMS",
                type = "ISOLATION",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 50,
                image = R.drawable.ex_hammer_curl,
                steps = listOf(
                    "Hold dumbbells with palms facing each other.",
                    "Curl smoothly upward without rotating your wrists.",
                    "Pause briefly at the top.",
                    "Lower under full control."
                )
            ),
            ex(
                id = "ha_overhead_ext",
                category = "Home Biceps & Triceps",
                title = "Overhead Triceps Extension",
                muscle = "TRICEPS",
                type = "ISOLATION",
                sets = "3",
                reps = "12",
                metric = "3 sets × 12",
                rest = 60,
                kcal = 45,
                image = R.drawable.ex_overhead_extension,
                steps = listOf(
                    "Hold a dumbbell overhead with both hands and elbows pointed forward.",
                    "Lower the weight slowly behind your head.",
                    "Keep upper arms stable and vertical.",
                    "Extend elbows back to lockout."
                )
            ),
            ex(
                id = "ha_dips",
                category = "Home Biceps & Triceps",
                title = "Bench Triceps Dips",
                muscle = "TRICEPS",
                type = "BODYWEIGHT",
                sets = "3",
                reps = "15",
                metric = "3 sets × 15",
                rest = 60,
                kcal = 50,
                image = R.drawable.ex_triceps_dips,
                steps = listOf(
                    "Place hands behind you on a sturdy bench or chair edge.",
                    "Lower your body straight down until elbows reach 90 degrees.",
                    "Keep shoulders down and back close to the bench.",
                    "Press evenly back to the top."
                )
            )
        ),

        "Plank & Core Burner" to listOf(
            ex(
                id = "pcb_plank",
                category = "Plank & Core Burner",
                title = "Forearm Plank",
                muscle = "CORE • ABS",
                type = "ISOMETRIC",
                sets = "3",
                reps = "00:45",
                metric = "3 × 00:45",
                rest = 30,
                kcal = 40,
                image = R.drawable.ex_plank,
                steps = listOf(
                    "Support yourself on forearms and toes with body in a straight line.",
                    "Brace abs and glutes tightly.",
                    "Keep neck neutral looking between your hands.",
                    "Hold steady for 45 seconds."
                )
            ),
            ex(
                id = "pcb_mountain_climber",
                category = "Plank & Core Burner",
                title = "Mountain Climbers",
                muscle = "ABS • CARDIO",
                type = "DYNAMIC",
                sets = "3",
                reps = "x 26",
                metric = "3 × 26",
                rest = 30,
                kcal = 50,
                image = R.drawable.ex_mountain_climber,
                steps = listOf(
                    "Start in a high plank with hands directly under your shoulders.",
                    "Drive one knee rapidly toward your chest while keeping hips low.",
                    "Switch legs quickly in a running motion.",
                    "Keep your core braced and back flat."
                )
            ),
            ex(
                id = "pcb_crossover_crunch",
                category = "Plank & Core Burner",
                title = "Crossover Crunches",
                muscle = "OBLIQUES • ABS",
                type = "CORE",
                sets = "3",
                reps = "x 14",
                metric = "3 × 14",
                rest = 30,
                kcal = 40,
                image = R.drawable.ex_crossover_crunch,
                steps = listOf(
                    "Lie on a mat with knees bent and hands lightly behind your head.",
                    "Lift your shoulder blades and twist one elbow toward the opposite knee.",
                    "Squeeze your obliques at the top.",
                    "Lower slowly and alternate sides."
                )
            ),
            ex(
                id = "pcb_cross_arm_crunch",
                category = "Plank & Core Burner",
                title = "Cross Arm Crunches",
                muscle = "UPPER ABS",
                type = "CORE",
                sets = "3",
                reps = "x 14",
                metric = "3 × 14",
                rest = 30,
                kcal = 40,
                image = R.drawable.ex_cross_arm_crunch,
                steps = listOf(
                    "Lie on your back with knees bent and arms crossed firmly over your chest.",
                    "Exhale and curl your upper torso toward your knees.",
                    "Pause at the top keeping lower back pressed into the mat.",
                    "Lower slowly with control."
                )
            ),
            ex(
                id = "pcb_bicycle_crunch",
                category = "Plank & Core Burner",
                title = "Bicycle Crunches",
                muscle = "ABS • OBLIQUES",
                type = "CORE",
                sets = "3",
                reps = "x 20",
                metric = "3 × 20",
                rest = 30,
                kcal = 40,
                image = R.drawable.ex_bicycle_crunch,
                steps = listOf(
                    "Lie on your mat with shoulders lifted slightly and legs off the floor.",
                    "Pedal legs in a smooth cycling motion while twisting opposite elbow to knee.",
                    "Extend the straight leg fully on each rep.",
                    "Move deliberately rather than rushing with neck strain."
                )
            )
        ),

        "Jumping Jacks & HIIT Cardio" to listOf(
            ex(
                id = "hiit_high_stepping",
                category = "Jumping Jacks & HIIT Cardio",
                title = "High Stepping",
                muscle = "CARDIO • LEGS",
                type = "HIIT",
                sets = "3",
                reps = "00:30",
                metric = "00:30 × 3",
                rest = 20,
                kcal = 55,
                image = R.drawable.ex_high_stepping,
                steps = listOf(
                    "Stand upright with feet hip-width apart.",
                    "Drive knees alternately up to hip height as fast as comfortably possible.",
                    "Pump your arms vigorously to keep rhythm.",
                    "Land softly on the balls of your feet."
                )
            ),
            ex(
                id = "hiit_jumping_jacks",
                category = "Jumping Jacks & HIIT Cardio",
                title = "Jumping Jacks",
                muscle = "FULL BODY • CARDIO",
                type = "HIIT",
                sets = "3",
                reps = "00:40",
                metric = "00:40 × 3",
                rest = 20,
                kcal = 60,
                image = R.drawable.ex_jumping_jacks,
                steps = listOf(
                    "Start with feet together and arms at your sides.",
                    "Jump feet out wide while swinging arms overhead in one smooth arc.",
                    "Jump feet back together as arms return to your sides.",
                    "Keep knees slightly soft on every landing."
                )
            ),
            ex(
                id = "hiit_mountain_climber",
                category = "Jumping Jacks & HIIT Cardio",
                title = "Mountain Climbers",
                muscle = "CORE • CARDIO",
                type = "HIIT",
                sets = "3",
                reps = "00:30",
                metric = "00:30 × 3",
                rest = 20,
                kcal = 65,
                image = R.drawable.ex_mountain_climber,
                steps = listOf(
                    "Hold a strong plank with hands under shoulders.",
                    "Alternate driving knees swiftly toward your chest.",
                    "Keep hips level without bouncing upward.",
                    "Breathe steadily through the 30-second burst."
                )
            ),
            ex(
                id = "hiit_burpees",
                category = "Jumping Jacks & HIIT Cardio",
                title = "Burpees",
                muscle = "FULL BODY • CONDITIONING",
                type = "HIIT",
                sets = "3",
                reps = "x 12",
                metric = "3 × 12",
                rest = 30,
                kcal = 70,
                image = R.drawable.ex_burpees,
                steps = listOf(
                    "Squat down and place hands on the floor in front of your feet.",
                    "Jump feet back into a plank, keeping core tight.",
                    "Hop feet forward toward your hands.",
                    "Explode upward into a vertical jump with arms raised."
                )
            ),
            ex(
                id = "hiit_jump_squat",
                category = "Jumping Jacks & HIIT Cardio",
                title = "Jump Squats",
                muscle = "QUADS • GLUTES",
                type = "HIIT",
                sets = "3",
                reps = "x 15",
                metric = "3 × 15",
                rest = 30,
                kcal = 60,
                image = R.drawable.ex_jump_squat,
                steps = listOf(
                    "Lower into an athletic squat with chest tall.",
                    "Jump straight upward powerfully.",
                    "Absorb the landing gently into the next squat.",
                    "Keep knees aligned with your toes."
                )
            )
        ),
        "Morning Energy Routine" to listOf(
            ex("me_jacks", "Morning Energy Routine", "Jumping Jacks", "FULL BODY • CARDIO", "WARMUP", "2", "30s", "2 × 30s", 20, 40, R.drawable.ex_jumping_jacks, listOf("Start with feet together and arms at your sides.", "Jump feet wide while raising arms overhead.", "Land softly on the balls of your feet.", "Keep a steady, rhythmic pace.")),
            ex("me_squats", "Morning Energy Routine", "Bodyweight Squats", "QUADS • GLUTES", "MOBILITY", "2", "x 15", "2 × 15", 30, 50, R.drawable.ex_air_squat, listOf("Stand shoulder-width apart with chest proud.", "Lower hips back and down until thighs are parallel.", "Drive through your heels to stand.", "Keep knees tracking over toes.")),
            ex("me_pushups", "Morning Energy Routine", "Push-Ups", "CHEST • CORE", "STRENGTH", "2", "x 10", "2 × 10", 30, 50, R.drawable.ex_pushup, listOf("Place hands slightly wider than shoulders.", "Lower chest toward the floor in a straight line.", "Press back up with core braced.", "Drop to knees if needed for clean form."))
        ),
        "High Intensity Fat Burn" to listOf(
            ex("fb_burpees", "High Intensity Fat Burn", "Burpees", "FULL BODY • HIIT", "HIIT", "3", "x 12", "3 × 12", 30, 100, R.drawable.ex_burpees, listOf("Squat down and place hands on the floor.", "Kick feet back into a plank position.", "Jump feet forward and explode upward.", "Land softly into the next rep.")),
            ex("fb_climbers", "High Intensity Fat Burn", "Mountain Climbers", "CORE • CARDIO", "HIIT", "3", "40s", "3 × 40s", 25, 95, R.drawable.ex_mountain_climber, listOf("Start in a strong high plank.", "Drive knees alternately toward your chest.", "Keep hips low and shoulders stacked over wrists.", "Breathe steadily throughout.")),
            ex("fb_jump_squats", "High Intensity Fat Burn", "Jump Squats", "QUADS • GLUTES", "HIIT", "3", "x 15", "3 × 15", 30, 95, R.drawable.ex_jump_squat, listOf("Lower into an athletic squat.", "Explode upward off the floor.", "Absorb the landing gently into the next squat.", "Keep chest lifted."))
        ),
        "Core & Stability Strength" to listOf(
            ex("cs_plank", "Core & Stability Strength", "Forearm Plank", "CORE • TRANSVERSE ABS", "ISOMETRIC", "3", "45s", "3 × 45s", 30, 55, R.drawable.ex_plank, listOf("Rest on forearms with elbows under shoulders.", "Form a straight line from head to heels.", "Squeeze glutes and brace your abs.", "Breathe steadily without sagging hips.")),
            ex("cs_bicycle", "Core & Stability Strength", "Bicycle Crunches", "OBLIQUES • ABS", "CORE", "3", "x 20", "3 × 20", 30, 60, R.drawable.ex_bicycle_crunch, listOf("Lie on your back with fingertips lightly behind ears.", "Bring opposite elbow toward opposite knee.", "Extend the other leg cleanly.", "Rotate through your torso smoothly.")),
            ex("cs_leg_raises", "Core & Stability Strength", "Hanging Leg Raises", "LOWER ABS", "CORE", "3", "x 12", "3 × 12", 30, 60, R.drawable.ex_hanging_leg_raise, listOf("Hang or lie flat with core braced.", "Raise straight legs smoothly without swinging.", "Lower slowly with control.", "Keep your lower back engaged."))
        ),
        "Full Body Muscle Sculpt" to listOf(
            ex("ms_pushups", "Full Body Muscle Sculpt", "Push-Ups", "CHEST • TRICEPS", "STRENGTH", "3", "x 12", "3 × 12", 45, 70, R.drawable.ex_pushup, listOf("Keep body rigid from head to heels.", "Lower chest to an inch above the floor.", "Press up powerfully.", "Keep elbows at a 45-degree angle.")),
            ex("ms_lunges", "Full Body Muscle Sculpt", "Walking Lunges", "QUADS • GLUTES", "STRENGTH", "3", "x 12 each", "3 × 12", 45, 90, R.drawable.ex_lunges, listOf("Step forward into a controlled lunge.", "Lower back knee toward the floor.", "Push through front heel to stand.", "Keep torso upright.")),
            ex("ms_squats", "Full Body Muscle Sculpt", "Tempo Squats", "LEGS • GLUTES", "STRENGTH", "3", "x 15", "3 × 15", 45, 100, R.drawable.ex_air_squat, listOf("Lower for a 2-second count.", "Pause briefly at the bottom.", "Drive up smoothly through mid-foot.", "Keep core tight throughout."))
        ),
        "Flexibility & Active Recovery" to listOf(
            ex("fr_plank_flow", "Flexibility & Active Recovery", "Controlled Plank Hold", "CORE • POSTURE", "RECOVERY", "2", "30s", "2 × 30s", 20, 35, R.drawable.ex_plank, listOf("Hold a gentle high or forearm plank.", "Focus on lengthening your spine.", "Take slow, deep breaths.", "Avoid tension in the neck.")),
            ex("fr_squat_stretch", "Flexibility & Active Recovery", "Full Body Stretching", "HIPS • MOBILITY", "MOBILITY", "2", "30s", "2 × 30s", 20, 30, R.drawable.ex_stretching, listOf("Sink gently into a comfortable stretch.", "Keep chest lifted and breathing steady.", "Never force a joint past comfortable range.", "Hold each position smoothly.")),
            ex("fr_lunge_stretch", "Flexibility & Active Recovery", "Hip Flexor Lunge Hold", "HIP FLEXORS • QUADS", "MOBILITY", "2", "30s each", "2 × 30s", 20, 30, R.drawable.ex_lunges, listOf("Step into a long, gentle lunge.", "Tuck your pelvis slightly to feel the hip flexor stretch.", "Keep shoulders relaxed.", "Switch sides smoothly."))
        )
    )

    private fun ex(
        id: String,
        category: String,
        title: String,
        muscle: String,
        type: String,
        sets: String,
        reps: String,
        metric: String,
        rest: Int,
        kcal: Int,
        image: Int,
        steps: List<String>
    ): ExerciseDetail = ExerciseDetail(
        id = id,
        categoryName = category,
        title = title,
        muscleTag = muscle,
        typeTag = type,
        sets = sets,
        reps = reps,
        restSeconds = rest,
        caloriesBurned = kcal,
        xpReward = 15,
        instructions = steps,
        imageRes = image,
        displayMetric = metric
    )

    fun isCategoryCompleted(categoryName: String?, completedIds: Set<String>): Boolean {
        val categoryDetail = getDetailForCategory(categoryName)
        if (completedIds.contains(categoryDetail.id)) return true
        val exercises = getExercisesForCategory(categoryName)
        return exercises.isNotEmpty() && exercises.all { completedIds.contains(it.id) }
    }

    fun completedExerciseCount(categoryName: String?, completedIds: Set<String>): Int {
        val categoryDetail = getDetailForCategory(categoryName)
        val exercises = getExercisesForCategory(categoryName)
        if (completedIds.contains(categoryDetail.id)) return exercises.size
        return exercises.count { completedIds.contains(it.id) }
    }

    fun getExercisesForCategory(categoryName: String?): List<ExerciseDetail> {
        val cleanName = categoryName?.trim().orEmpty()
        val resolvedName = if (cleanName.isEmpty() || cleanName.equals("Chest Day", ignoreCase = true)) {
            "Chest & Triceps"
        } else {
            cleanName
        }
        exercisesByCategory[resolvedName]?.let { return it }
        return listOf(getDetailForCategory(resolvedName))
    }

    fun getDetailForCategory(categoryName: String?): ExerciseDetail {
        val cleanName = categoryName?.trim().orEmpty()
        if (cleanName.isEmpty() || cleanName.equals("Chest Day", ignoreCase = true)) {
            return detailsByCategory["Chest & Triceps"]!!
        }
        detailsByCategory[cleanName]?.let { return it }

        val isCardio = cleanName.contains("Cardio", ignoreCase = true) ||
            cleanName.contains("HIIT", ignoreCase = true) ||
            cleanName.contains("Fat Burn", ignoreCase = true)
        val isRecovery = cleanName.contains("Recovery", ignoreCase = true) ||
            cleanName.contains("Flexibility", ignoreCase = true)

        return ExerciseDetail(
            id = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_"),
            categoryName = cleanName,
            title = cleanName,
            muscleTag = when {
                isCardio -> "CARDIO • FULL BODY"
                isRecovery -> "MOBILITY • RECOVERY"
                else -> "FULL BODY • STRENGTH"
            },
            typeTag = when {
                isCardio -> "HIIT"
                isRecovery -> "MOBILITY"
                else -> "GUIDED PLAN"
            },
            sets = if (isRecovery) "3" else "4",
            reps = if (isCardio) "45s" else if (isRecovery) "60s" else "10-12",
            restSeconds = if (isCardio) 30 else 60,
            caloriesBurned = if (isCardio) 310 else if (isRecovery) 130 else 260,
            xpReward = if (isCardio) 55 else 50,
            instructions = listOf(
                "Begin with a 3-minute dynamic warm-up to activate your joints and raise your heart rate.",
                "Perform the primary movement for $cleanName with slow, controlled form and steady breathing.",
                "Focus on full range of motion and core engagement across every repetition.",
                "Complete all sets, rest as scheduled, and finish with light stretching and hydration."
            ),
            imageRes = when {
                isCardio -> R.drawable.ex_jumping_jacks
                isRecovery -> R.drawable.ex_stretching
                else -> R.drawable.ex_air_squat
            },
            displayMetric = if (isCardio) "00:45 × 4" else if (isRecovery) "01:00 × 3" else "4 sets × 10-12"
        )
    }

    fun personalizedPlanForProfile(profile: UserProfile): List<WorkoutCategory> {
        val pref = profile.workoutPreference.lowercase()
        val goal = profile.fitnessGoal.lowercase()
        val pool = when {
            pref.contains("home") && !pref.contains("both") -> homeWorkouts
            pref.contains("both") -> gymWorkouts.take(4) + homeWorkouts.take(3)
            else -> gymWorkouts
        }

        val ordered = when {
            goal.contains("lose") -> pool.sortedByDescending {
                it.title.contains("Cardio", ignoreCase = true) ||
                    it.title.contains("HIIT", ignoreCase = true) ||
                    it.title.contains("Legs", ignoreCase = true) ||
                    it.title.contains("Squats", ignoreCase = true)
            }
            goal.contains("stamina") -> pool.sortedByDescending {
                it.title.contains("Cardio", ignoreCase = true) ||
                    it.title.contains("HIIT", ignoreCase = true) ||
                    it.title.contains("Core", ignoreCase = true)
            }
            goal.contains("muscle") -> pool.sortedByDescending {
                it.title.contains("Chest", ignoreCase = true) ||
                    it.title.contains("Back", ignoreCase = true) ||
                    it.title.contains("Legs", ignoreCase = true) ||
                    it.title.contains("Push-ups", ignoreCase = true)
            }
            else -> pool
        }

        val targetCount = profile.workoutFrequencyPerWeek.coerceIn(3, ordered.size)
        return ordered.take(targetCount)
    }

    fun recommendedWorkoutForProfile(profile: UserProfile): ExerciseDetail {
        val plan = personalizedPlanForProfile(profile)
        if (plan.isEmpty()) return getDetailForCategory("Chest & Triceps")
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val pick = plan.firstOrNull { cat ->
            val detail = getDetailForCategory(cat.title)
            !profile.completedWorkoutsToday.contains(detail.id)
        } ?: plan[dayIndex % plan.size]
        return getDetailForCategory(pick.title)
    }
}
