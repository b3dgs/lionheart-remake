# Shared game
Keep Java free of Android, AWT and backend types. Use the platform and renderer contracts.
Allocate persistent state once, update in fixed steps, then submit a cleared command buffer.
Exercise both launchers after changing the loop. Keep each game rule covered by a headless test here.
Packages, what each may call and the step order are in [docs/architecture.md](../docs/architecture.md); write a package-info.java in each package.
