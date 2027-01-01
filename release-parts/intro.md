# 1.2.81 시즌3 어비스 입문 난이도

해저에 버려진 신전·환영의 닻·진홍의 요람에 기존 row/choose/InlinePanel을 사용한 입문·어려움 선택을 추가했습니다. season3_intro를 별도 저장하며 설정이 없으면 기존 어려움을 유지합니다. 시즌2 hard2와 레이드 raid_hard 저장 값은 바꾸지 않습니다. 시작 시 목적지가 시즌3일 때만 기존 캡처 boolean 경로로 입문 선택을 전달하며 시작 로그에도 올바른 난이도를 표시합니다.

시즌3 인식은 기존 AbyssEntryVision.phrase의 입문/어려움 두 탭과 좌우 순서를 확인한 뒤 선택한 탭의 실제 OCR 영역을 DIFFICULTY 좌표로 사용합니다. 기존 amber around type4/0.11초과 조건을 유지합니다. 누락/불명확한 위치를 추정하지 않습니다. Engine의2.5초 반영 대기·연속2회 색상 확인·재입장 및 세션·전경·영역·GestureGate 검사는 변경하지 않았습니다. 기존 시작 오류 수정·최적화·AI 기능도 보존합니다.

최종 실제 helper/인식/Engine의 DEX→JVM 변환을 사용한 IntroTest410개와 기존 EngineScrollTest17개를 통과했습니다. 세 시즌3 던전×두 난이도×4분석 크기, UI 저장/다시열기, 잘못된 선택/문구누락/색상 임계값/반영대기/파티 재입장, 시즌2 세 던전의 두 난이도를 검사했습니다. 제어 OCR/색상 및 Android 대역이며 실제 기기 ML Kit·UI·게임 입장은 미검증입니다. 전체286클래스/앱필드접근4795개 연결검사0오류, 최종DEX재분해·기존서명·16KB ZIP정렬·manifest1.2.81/code102·ZIP/리소스/다른DEX 보존을 검증했습니다. maintenance/season3-intro 참조.

