# 인계 문서

## 요구사항 (사용자 발화)
유튜브 등에서 이 앱으로 "공유"하면 동영상을 자동으로 MP3로 변환해 지정한 폴더에 저장하는 안드로이드 앱.

## 이번 범위와 완료 조건
1. 앱 화면에서 저장 폴더 지정(재시작 후에도 유지)
2. 공유(ACTION_SEND text/plain)로 받은 링크를 백그라운드에서 MP3로 저장
3. 진행·완료·실패 알림
4. 앱 화면의 yt-dlp 업데이트 버튼
- 검증: 단위 테스트, `assembleDebug`, 에뮬레이터(pixel34)에서 공유 → 파일 생성 확인
- push·배포 없음

## 환경
JAVA_HOME(JDK 17), ANDROID_HOME 설정됨. youtubedl-android 0.18.1 (library, ffmpeg). 위임: `codex exec -m gpt-6-luna`

## 진행 상황
- [ ] 코드 작성
- [ ] 빌드 (라이브러리 다운로드 약 200MB, 사용자 승인 필요)
- [ ] 에뮬레이터 검증
