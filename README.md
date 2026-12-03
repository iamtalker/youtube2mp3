# Share2MP3

유튜브 등에서 **공유 → Share2MP3**를 누르면 음성을 MP3로 바꿔 지정한 폴더에 저장하는 안드로이드 앱입니다.

## 기능
- 공유창 상단의 바로가기 줄에 "MP3 저장"으로 노출 (순서는 안드로이드가 정함. 공유창에서 앱 고정이 되면 고정해 두세요)
- 공유한 링크를 백그라운드에서 MP3로 저장 (여러 개를 공유하면 차례로 처리)
- 저장 폴더 지정 (앱을 다시 켜도 유지)
- 같은 이름의 파일은 덮어쓰지 않고 `(1)`, `(2)`를 붙임
- 단계(정보 확인·내려받기·변환·저장)와 경과 시간을 알림에 표시, 취소 버튼
- 3분 동안 진행이 없으면 자동 중단하고 단계와 마지막 출력을 실패 알림에 표시
- 완료·실패 알림
- yt-dlp(다운로드 엔진) 자동 업데이트: 변환 전에 하루 한 번, 앱 업데이트 직후에도 확인 (수동 버튼도 있음)
- 앱 자동 업데이트: 앱을 열면 6시간에 한 번 GitHub 최신 릴리스를 확인하고, 누르면 받아서 설치 화면을 엶 (끄기 가능, 마지막 "설치"는 직접 눌러야 함)

## 요구 사항
- Android 8.0 이상, arm64-v8a 기기 (APK 약 54MB)

## 사용법
1. [릴리즈 페이지](https://github.com/iamtalker/youtube2mp3/releases)에서 `Share2MP3.apk`를 받아 휴대폰에 설치합니다("출처를 알 수 없는 앱" 허용 필요).
2. 앱을 열어 알림을 허용합니다.
3. **저장 폴더 선택**을 합니다. 덮어 설치(업데이트)하면 유지되고, 삭제 후 다시 설치하면 다시 선택해야 합니다.
4. 유튜브에서 **공유 → Share2MP3**를 누릅니다.

다운로드가 실패하기 시작하면 **YT-DLP 업데이트**를 눌러 보세요.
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
| `Updater.kt`, `Shim.kt` | 앱 업데이트 확인·받기·설치 |
| `Progress.kt` | 단계 판별, 진행 문구, 멈춤 감지 |
| `Links.kt` | 링크 추출, 오류 문구 정리 |

## 릴리스 규칙
- 태그(`v1.2`)와 `versionName`(`1.2`)을 맞추고 `versionCode`를 올립니다.
- 릴리스마다 APK를 하나만 올립니다. 사전 릴리스로 만들지 않습니다.
- 같은 서명이어야 덮어 설치됩니다(현재 디버그 서명이라 같은 PC에서 빌드해야 함).

## 검증 상태
단위 테스트와 Android 14 에뮬레이터(x86_64 빌드)에서 확인했습니다. arm64 빌드는 에뮬레이터의 ARM 변환에서 FFmpeg가 실행되지 않아 변환을 확인하지 못했습니다. 실제 휴대폰에서는 v1.1의 변환 동작을 사용자가 확인했습니다. 공유창 바로가기 줄 노출과 긴 영상은 아직 확인하지 않았습니다.

## 사용한 오픈소스
[youtubedl-android](https://github.com/yausername/youtubedl-android)(GPL-3.0), [yt-dlp](https://github.com/yt-dlp/yt-dlp), [FFmpeg](https://ffmpeg.org/)

## 라이선스
[GPL-3.0](LICENSE)

## 주의
본인 콘텐츠나 다운로드가 허용된 콘텐츠에만 사용하세요. 서비스 약관과 저작권법을 지킬 책임은 사용자에게 있습니다.
