v1.2.72 / code93: 다운로드 센터 연결

UpdateLinks.link는 메타데이터의 APK 주소와 관계없이 고정 HTTPS 다운로드 센터(https://nyacro-download.partedjelly8.chatgpt.site)를 반환합니다. 브라우저 선택·실패 시 복사/재시도·상태 안내를 유지합니다. APK URL 자체는 latest.json에서 직접 다운로드 주소로 유지해 구버전 업데이트와 사이트의 파일 링크가 순환하지 않습니다.

기존 설치 버전 비교·실행 중 알림 보류·게임 동작·오류 자료·BGM·권한을 유지합니다. 기존 앱의 연결을 받으려면 새 APK를 한번 직접 받아 업데이트해야 합니다. JVM Android 대역 검사와 최종 DEX 비교/서명·ZIP 정렬·버전 검사를 통과했으며 실제 S26 브라우저/설치는 미검증입니다.

integration-1.2.72.patch는 두 버전 표시 클래스 변경입니다. 실제 UpdateLinks.java를 Android35/D8 min-api30으로 컴파일하며 UiMotion stub은 APK에 포함하지 않습니다.

v1.2.71 / code92: 업데이트 버튼 반응 개선

UpdateUi.Notice의 다운로드 클릭은 예외 처리 없이 ACTION_VIEW를 호출했습니다. UpdateLinks.open은 브라우저 선택창을 명시적으로 열고 선택/다운로드 안내와 선택 가능한 주소를 상태에 표시합니다. 시작 실패는 안내창의 링크 복사·재시도를 제공하며 UiMotion.button을 사용합니다. HTTPS·호스트·userinfo 검증을 유지하고 주소가 없는 경우 공식 저장소 APK 주소를 사용합니다. 패키지 설치·알 수 없는 앱 허용·보안 기능을 자동 조작하지 않습니다. 기존 앱에서 버튼이 동작하지 않으면 이 버전의 APK를 직접 받아 업데이트해야 합니다.

UI Panel/Notice의5곳에는 오래된 versionCode76 상수가 남아 있었습니다. 실제 PackageManager의 getLongVersionCode로 비교/안내 읽음 상태를 처리해 동일 버전·더 낮은 버전을 새 버전으로 표시하지 않습니다. 네트워크 Updater 자체는 이미 실제 설치 버전을 사용하므로 변경하지 않습니다. 열려 있는 안내창 때문에 Panel.open이 거절되면 닫고 재시도하도록 알립니다. 게임 실행 중 자동 알림 보류 규칙은 변경하지 않았습니다.

tests/run_tests.py --android-jar <Android35/android.jar>는 실제 Java helper를 JVM Android 대역으로 검사합니다: 정상·누락·잘못된 URL/자격 포함 URL, 명시적 BROWSABLE 선택창, 열기 거절/핸들러 오류, 설치 버전과 이후 버전·조회 실패. OS 브라우저/설치 UI 자체는 실행하지 않습니다. 실제 S26 울트라 증상의 원인을 확정하거나 실기기 성공을 주장하지 마세요.

integration-1.2.71.patch는 연결/버전4개 클래스 변경입니다. 새로운 UpdateLinks만 Android35·D8 min-api30으로 컴파일하고 UiMotion 컴파일용 stub은 제외합니다. 기존 APK의 클래스/리소스/BGM/권한을 유지하고 manifest 버전만 변경합니다. APK 서명·16KB 정렬·ZIP·최종 DEX 재분해 검사를 통과했습니다.
