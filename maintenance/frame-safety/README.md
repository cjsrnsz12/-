# 1.2.73 화면 전환 종료 방어

첨부 모바일 기록에는 클리어 터치 직후 Android reason=4 종료만 있으며 실제 예외 스택·화면은 없습니다. 이 기기 원인을 확정하거나 실기기 재현 성공을 주장하지 마세요.

MacroService$4의 어비스·레이드 메인 스레드 결과 처리에는 finally로 캡처만 반환한 후 예외를 다시 던지는 경로가 있었습니다. RuntimeException에 한해 FrameSafety로 매크로를 중지하고 기존 로컬 오류 안내를 남긴 뒤 캡처 임대를 해제하고 busy를 풀어 앱 전체 종료를 방어합니다. Error 등 치명 오류의 원래 전파는 유지합니다. 정상 판단·세션/전경/영역·GestureGate 검사를 바꾸지 않습니다.

터치의 Path/StrokeDescription/Builder 생성도 기존 RuntimeException 처리 안으로 넣었습니다. 실패하면 기존 stopError를 사용하고 상세 예외를 로컬에 기록합니다.

CrashJournal은 실제 Java 예외의 클래스·메시지·스택/원인을 정제·최대12k자로 기록합니다. 최초 Activity 실행 및 실행 시작 시 설치하고 기존 Android uncaught handler를 그대로 호출합니다. 이 처리로 치명 오류를 숨기거나 계속 동작하지 않습니다. AtomicFile을 사용하고24시간 지난 자료를 정리합니다. Evidence.attach는 같은 실행 이후·오류 이전30초 이내 자료만 기존 오류 로그와 합치며 공개 전송은 매번 기존 사용자 동의를 따릅니다. 자동 업로드·권한 추가는 없습니다.

JVM Android 대역 검사: 예외 시 정지·프레임 반환·busy 해제, 안내/정리 재실패, 기본 handler 한 번 위임, 예외 시간·실행 분리, 자격 정보 정제·크기 제한·오류 첨부. 기존 사진/로그/닉네임/다운로드 ZIP/실패 정리 검사를 통과했습니다. 최종 DEX252개 클래스 재분해 비교, 기존 인증서·16KB ZIP 정렬·패키지·버전·ZIP 내용 보존을 검증했습니다. 실제 Android 기기는 미검증입니다.

integration-1.2.73.patch는1.2.72 기준 연결/버전 변경입니다. Java helpers와 Evidence를 Android35/D8 min-api30으로 컴파일하고 MacroService/PublicErrors 컴파일용 stubs는 APK에 포함하지 않습니다. 기존 APK의 classes3.dex 및 manifest 버전만 교체하고 리소스·음원·권한·기타DEX는 보존합니다.
