# Share2MP3

유튜브 등에서 **공유 → Share2MP3**를 누르면 음성을 MP3로 바꿔 지정한 폴더에 저장하는 안드로이드 앱 (Android 8 이상).

## 사용법
1. `Share2MP3.apk`를 휴대폰에 옮겨 설치합니다("출처를 알 수 없는 앱" 허용 필요).
2. 앱을 열어 알림을 허용하고, **yt-dlp 업데이트**를 한 번 누른 뒤, **저장 폴더 선택**을 합니다.
3. 유튜브에서 **공유 → Share2MP3**. 결과는 알림으로 알려줍니다.

다운로드가 실패하기 시작하면 **yt-dlp 업데이트**를 다시 누르세요.
재생목록 링크는 영상 하나만 받습니다. 본인 콘텐츠나 다운로드가 허용된 콘텐츠에만 사용하세요.

## 빌드
JDK 17과 Android SDK가 필요합니다.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

결과: `app/build/outputs/apk/debug/app-debug.apk` (디버그 서명)
