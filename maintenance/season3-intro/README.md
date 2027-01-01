# 1.2.81 시즌3 어비스 입문 난이도

해저에 버려진 신전·환영의 닻·진홍의 요람의 고정 ‘어려움’ 표시를 기존
난이도 행/펼침 선택 메뉴를 사용한 ‘입문 / 어려움’ 선택으로 변경합니다.
MainActivity.row/choose를 그대로 사용하므로 기존 버튼 모션과 InlinePanel을 유지합니다.

## 설정과 실행

- `season3_intro`를 별도로 저장합니다. 기존 설정이 없으면 어려움을 유지합니다.
- 시즌2의 `hard2`와 레이드의 `raid_hard` 설정은 바꾸지 않습니다.
- 시작 시 목적지가 시즌3인 경우에만 해당 선택을 기존 캡처별 boolean 전달 경로로
  전달합니다. 내부 `MacroService.hard2`/`Vision.hard2`는 시즌2에서는 기존 의미,
  시즌3에서는 입문 선택을 뜻합니다. 저장된 `hard2` 자체를 덮어쓰지 않습니다.
- 시작 로그에도 시즌3는 입문/어려움을 정확히 표시합니다.
- 파티원 모드의 기존 목적지/난이도 비활성 분기와 레이드는 수정하지 않습니다.

## 게임 화면 인식

AbyssDifficultyVision의 시즌3 분기만 Season3Entry.read로 연결합니다.
기존 AbyssEntryVision.phrase가 읽는 높이0.15~0.23의 ‘입문’과 ‘어려움’ 두 탭과
좌우 순서를 확인한 뒤 선택한 난이도의 실제 OCR 사각형을 DIFFICULTY 좌표로 사용합니다.
기존 amber 판정(around type4,0.11초과)을 같은 목표 사각형에 적용합니다.
누락/순서 불명확 시 difficultyTargetMissing으로 대기하며 좌표를 추정하지 않습니다.

Engine은 변경하지 않습니다. 기존 선택 후2.5초 반영 대기·색상2회 확인·누락 시
초기화·솔로/파티 진입·보상 이후 재입장 처리와 전경/영역/세션/GestureGate 검사를
그대로 사용합니다.1.2.77 시작 오류 수정,1.2.78 최적화,1.2.79/80 AI 기능도 보존합니다.

## 검사

최종 APK의 실제 Season3Entry/AbyssEntryVision/AbyssDifficultyVision/Engine을
dex2jar2.4 및 ASM9.5로 JVM 테스트용 변환했습니다. Android UI/Bitmap/Rect와 OCR
결과/색상 밀도는 tests의 제어 대역입니다. 실제 ML Kit·게임·태블릿 실행 검사가 아닙니다.

IntroTest410개: 세 시즌3 던전×두 난이도×4분석 크기(709×1536,800×1000,
1080×2340,1600×2560), UI 선택/저장/재열기, 시즌2 설정 분리, 목표 탭 좌표,
다른 탭 선택 상태, 선택 반영 대기, 연속 확인, 파티 보상 이후 재선택/재입장,
글자 누락/잘못된 순서/범위 밖/색상 임계값, 기존 시즌2 세 던전의 두 난이도 회귀.
기존 EngineScrollTest17개도 통과했습니다.

최종 DEX 필드 연결/클래스 변경 범위, 동일 인증서·16KB ZIP 정렬·패키지·버전
1.2.81/code102, ZIP CRC, 다른 DEX·리소스·음원·권한 보존을 검사합니다.
실제 기기 OCR·클릭 및 게임 입장 성공은 미검증입니다.

## 재현 빌드

1. 원본1.2.80 APK의 classes3.dex를 단독 APK로 만들어 apktool2.12.1로 분해합니다.
2. Android35로 Season3Entry.java를 Java11 타겟으로 컴파일합니다. MainActivity,
   Vision,Engine,AbyssEntryVision,AbyssDestinations는 실제 서명과 같은 컴파일용
   대역을 제공합니다. 이 대역은 DEX/APK에 넣지 않습니다.
3. D8 min-api30에 Season3Entry*.class만 입력하고 출력 DEX를 apktool로 분해합니다.
4. connect.py를 원본 분해 폴더에 실행하고 Season3Entry*.smali만 추가합니다.
5. apktool b -na -api30으로 조립한 후 package.py BASE_APK CLASSES3_DEX UNSIGNED_APK를
   실행합니다. zipalign -P16 후 기존 키로 서명하고 최종 APK를 다시 분해해 검사합니다.
6. IntroReframe은 테스트 JAR에 필요한 실제 앱 클래스만 추출하고 JVM stack map을
   계산합니다. tests의 대역과 IntroTest를 해당 JAR 및 android.jar로 컴파일·실행하고,
   기존 EngineScrollTest도 같은 JAR로 실행합니다. 이 JAR는 APK에 넣지 않습니다.

실제 변경 클래스는 MainActivity,MacroService,AbyssDifficultyVision,ReleaseInfo와
새 Season3Entry/합성 클래스입니다. 서명 자료와 사용자 오류 기록은 소스에 넣지 않습니다.
