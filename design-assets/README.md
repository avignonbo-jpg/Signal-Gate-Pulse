# Design Assets

`shield-sg-dashboard.png` is the current dashboard hero shield image. It is a copy of `android/app/src/main/res/drawable/shield_sg_hero.png` (231x294, transparent PNG).

## How to swap the dashboard shield image

1. Prepare the new shield as a PNG with a transparent background. Remove any checkerboard or plain backdrop first.
2. Replace `android/app/src/main/res/drawable/shield_sg_hero.png` with the new PNG. Keep the file name the same so the dashboard code does not need edits.
3. If the new image should have a cyan glow around the SG letters, bake that glow into the PNG before adding it.
4. Update this copy (`shield-sg-dashboard.png`) so the source asset matches the drawable.
5. Rebuild the app and check the dashboard hero. The card uses a 78.dp tall box with the image at `requiredHeight(98.dp)`.

The old `shield_logo.png` is separate. It is still used for onboarding, notifications, and the launcher icon.
