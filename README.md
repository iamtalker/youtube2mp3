# Share2MP3

유튜브 등에서 **공유 → Share2MP3**를 누르면 음성을 MP3로 바꿔 지정한 폴더에 저장하는 안드로이드 앱입니다.

## 기능
- 공유한 링크를 백그라운드에서 MP3로 저장 (여러 개를 공유하면 차례로 처리)
- 저장 폴더 지정 (앱을 다시 켜도 유지)
- 같은 이름의 파일은 덮어쓰지 않고 `(1)`, `(2)`를 붙임
- 단계(정보 확인·내려받기·변환·저장)와 경과 시간을 알림에 표시, 취소 버튼
- 3분 동안 진행이 없으면 자동 중단하고 단계와 마지막 출력을 실패 알림에 표시
- 완료·실패 알림
- 앱 안에서 yt-dlp 업데이트

## 요구 사항
- Android 8.0 이상, arm64-v8a 기기 (APK 약 54MB)

## 사용법
1. [릴리즈 페이지](https://github.com/iamtalker/youtube2mp3/releases)에서 `Share2MP3.apk`를 받아 휴대폰에 설치합니다("출처를 알 수 없는 앱" 허용 필요).
2. 앱을 열어 알림을 허용합니다.
3. **YT-DLP 업데이트**를 한 번 누릅니다. 내장된 yt-dlp는 오래된 버전입니다.
4. **저장 폴더 선택**을 합니다.
5. 유튜브에서 **공유 → Share2MP3**를 누릅니다.

다운로드가 실패하기 시작하면 yt-dlp를 다시 업데이트하세요.
재생목록 링크는 영상 하나만 받습니다.

## 빌드
JDK 17과 Android SDK(API 36)가 필요합니다. `ANDROID_HOME`을 설정하거나 `local.properties`에 `sdk.dir`을 적으세요.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

결과: `app/build/outputs/apk/debug/app-debug.apk` (디버그 서명, arm64 전용). x86_64 에뮬레이터용은 `-Pabi=x86_64`를 붙여 빌드합니다.

## 구조
`app/src/main/java/com/example/share2mp3/`

| 파일 | 역할 |
|---|---|
| `MainActivity.kt` | 저장 폴더 선택, yt-dlp 업데이트 |
| `ShareActivity.kt` | 공유 받기 |
| `DownloadService.kt` | 다운로드, MP3 변환, 저장, 알림 |
| `Progress.kt` | 단계 판별, 진행 문구, 멈춤 감지 |
| `Links.kt` | 링크 추출, 오류 문구 정리 |

## 검증 상태
단위 테스트와 Android 14 에뮬레이터(x86_64 빌드)에서 확인했습니다. arm64 빌드는 에뮬레이터의 ARM 변환에서 FFmpeg가 실행되지 않아 변환을 확인하지 못했습니다. 실제 휴대폰, 유튜브 앱의 공유 메뉴, 긴 영상은 아직 확인하지 않았습니다.

## 사용한 오픈소스
[youtubedl-android](https://github.com/yausername/youtubedl-android)(GPL-3.0), [yt-dlp](https://github.com/yt-dlp/yt-dlp), [FFmpeg](https://ffmpeg.org/)

## 주의
본인 콘텐츠나 다운로드가 허용된 콘텐츠에만 사용하세요. 서비스 약관과 저작권법을 지킬 책임은 사용자에게 있습니다.
