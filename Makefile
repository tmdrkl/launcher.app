.PHONY: debug release install install-release clean

debug:
	./gradlew assembleDebug

release:
	./gradlew assembleRelease

install: debug
	adb install -r app/build/outputs/apk/debug/app-debug.apk

install-release: release
	adb install -r app/build/outputs/apk/release/app-release.apk

clean:
	./gradlew clean
