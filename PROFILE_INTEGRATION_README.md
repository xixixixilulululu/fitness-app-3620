# Fitness App 3620 — Profile feature integration

This is a **separate proposed implementation**, based on the ZIP you uploaded. It does not automatically change the GitHub repository. Ask teammates to review the shared navigation changes before merging.

## What is included

- New `ProfileFragment.java` + `fragment_profile.xml` to match your existing Material Components UI
- New `ProfilePreferences.java` (separate SharedPreferences file) to save name, weight in kg, fitness goal and lifestyle
- Before/after photo selection via Android's Open Document picker, with saved local URI permissions and downsampled previews
- New `ic_profile.xml` vector drawable
- Minimal additions to `MainActivity.java`, `bottom_navigation.xml`, and `strings.xml` to show the fourth **Profile** tab

The app's existing Home, My Plan, Rewards, workout records, Gradle configuration and AndroidManifest.xml have **not** been changed. The Profile goal is independent of the plan-builder goal; editing one does not change the other. No cloud account or online backup is provided. Photos and profile information are local to the device; SharedPreferences should not be treated as secure storage for sensitive personal information.

## Safe installation

1. **Do not overwrite your GitHub checkout with the full ZIP.** Use the ZIP for review, or apply the changed files on a dedicated branch.
2. In Android Studio Terminal, run `git status` to ensure there are no uncommitted edits, then create a feature branch from your current working branch:

   ```bash
   git switch App-Home
   git switch -c feature/profile-review
   ```

   If that branch name already exists, choose a different one.
3. Extract the `FitnessApp-Profile-Changes.zip` package, then copy its `app/` directory **into the project root** so the new and modified files land at the same paths. Confirm file names before accepting overwrites. It changes only the seven source paths listed below.
4. Run **Sync Project with Gradle Files**, then `./gradlew :app:assembleDebug` on your MacBook, and test the Profile tab on a phone/emulator.
5. Confirm your personal details save across app restarts, choose before/after photos, and confirm Home/My Plan/Rewards still work.
6. Review `git diff`, commit and push to your new branch, then ask a teammate to review a pull request. **Do not merge the shared navigation change into main before the team agrees on the fourth tab.**

## Changed files

- `app/src/main/java/edu/kean/fitnessapp/data/ProfilePreferences.java` (new)
- `app/src/main/java/edu/kean/fitnessapp/ui/profile/ProfileFragment.java` (new)
- `app/src/main/res/layout/fragment_profile.xml` (new)
- `app/src/main/res/drawable/ic_profile.xml` (new)
- `app/src/main/java/edu/kean/fitnessapp/MainActivity.java` (modified)
- `app/src/main/res/menu/bottom_navigation.xml` (modified)
- `app/src/main/res/values/strings.xml` (modified)

## About verification

The XML files have been parsed and reference checks performed in this workspace, but a complete Android Gradle build and device test were **not** run here. Validate on your own Android Studio installation before merging.
