# CampusVerse build verification

This branch is based on the latest `feature/campusverse-campus-quad` implementation.

The Android CI run must verify:
- CameraX `ListenableFuture` compile dependency.
- ML Kit pose-angle calculation using Android `PointF.x` and `PointF.y`.
- Ludo fitness power-up result handling and shared game-state updates.
- Offline Game Master activity registration and Campus Quad navigation.

A successful CI build confirms compilation and lint only. It does not replace Firebase configuration with the owner's `app/google-services.json`, two-device Nearby testing, or camera exercise validation on a physical phone.
