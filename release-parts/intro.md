# 1.2.77 시작 직후 종료 수정

첨부 Java 예외는 Engine.step의 NoSuchFieldError(season3Scroll)입니다. 첨부 자체는1.2.74/API37이며 사용자 설명인S7/1.2.75와 같은 실행이라고 단정하지 않습니다.1.2.75/76 APK에서도 Engine/Vision이 참조하는 Engine$Facts.season3Scroll:Z 선언 누락을 확인했고 해당 package-private boolean 필드만 추가했습니다. 예외를 숨기거나 기존 인식·행동·세션/전경/영역/GestureGate 검사를 변경하지 않습니다.

실제 원본1.2.75/76의 Engine을 DEX→JVM 변환해 동일한 시작 오류를 재현했고, 최종APK의 실제 Engine으로 시작·시즌별 목록·솔로/파티·재입장·행동 간격·reset·미션 우선처리17개 검사를 통과했습니다. 전체276클래스/앱필드접근4716개의 연결검사0오류. 최종DEX재분해 비교는 Engine$Facts 및2개 버전표시 클래스만 변경됐습니다. 기존서명·16KB ZIP정렬·manifest1.2.77/code98·ZIP무결성·다른DEX/리소스/음원/권한 보존을 검증했습니다. 실제S7 게임실행은 미검증입니다. maintenance/season-scroll 참조.

