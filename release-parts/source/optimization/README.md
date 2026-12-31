# 1.2.78 태블릿 화면 검사 최적화

변경 범위는 모바일 화면 영역 검사의 픽셀 읽기와 무효 캡처의 조기 반환입니다.
OCR 해상도·주기·임계값·판정·클릭·보상·재입장·부활·음식·사진/로그 정책은
변경하지 않습니다.1.2.77의season3Scroll누락 수정도 보존합니다.

## 행 읽기 재사용

ScreenGeometry.blackColumn은25개 높이의 픽셀을 여러 열에서 반복 검사합니다.
기존 MacroService$4$1.color는 매번 Bitmap.getPixel을 호출했습니다.
조작창 마스킹 분기는 그대로 두고 마지막 getPixel만 GeometryRows.color로 연결합니다.

GeometryRows는 불변 소프트웨어 캡처의 같은 행을 getPixels로 한 번 읽습니다.
작업 스레드별 최대25행·너비4096·최대400KiB의int배열을 재사용하며,
새 Bitmap이면 행 데이터를 전부 다시 읽고 너비 변경 시 이전 배열을 해제합니다.
Bitmap은WeakReference로만 참조합니다. 실제 캡처Bitmap은 기존finally에서 반환됩니다.
mutable/recycled/범위 밖/너비 초과/26번째 행은 원래getPixel로 처리합니다.
픽셀 값·좌표·마스킹·원래 예외를 바꾸지 않고 새 캡처·저장·전송은 추가하지 않습니다.

실제APK의ScreenGeometry를DEX→JVM으로 변환하고 Bitmap API대역으로 비교한
2560×1600 검은 여백 사례는getPixel9254회→0회/getPixels25회입니다.
이는API호출 횟수 검사이며 실제Android기기의 속도·배터리·발열 측정이 아닙니다.
상시 전체화면 복사 메모리가 줄었다고 주장하지 않습니다.

## 무효 캡처 조기 반환

MacroService$4.lambda$onSuccess$3에서 하드웨어 프레임을 래핑·소프트웨어 복사하기
직전에CaptureFreshness.keep을 호출합니다. destroyed/running/generation으로 무효인
프레임은HardwareBuffer를 닫고finally로finishCapture(null)를 호출합니다.
정상 프레임은 그대로 진행합니다. 기존 결과 처리의 세션·전경·영역·GestureGate는
모두 유지하며, 이후 상태가 변경되었을 때도 원래 결과 단계의 검사가 적용됩니다.

## 검증과 한계

- 실제 최종DEX의ScreenGeometry/GeometryRows/CaptureFreshness를dex2jar2.4로
  JVM변환하고ASM9.5로테스트JAR의stackmap만보완합니다. 이 변환은APK에 넣지 않습니다.
- OptimizationTest3090개: 여백/세로/가로/부분창/마스킹/검은화면/크기초과,
  픽셀 동일성·행배열재사용·새프레임/너비변경·범위밖·recycle·mutable·25행한도·
  스레드분리·실행/정지/파괴/세대변경 조합·close실패 시finally정리.
- 기존EngineScrollTest17개: 시작·시즌별선택·솔로/파티·보상후재입장·클릭간격·reset·미션.
- 전체앱필드연결, 최종DEX재분해, 서명·16KB ZIP정렬·manifest1.2.78/code99·ZIP CRC,
  다른DEX/리소스/음원/권한보존을 검사합니다.
- S7 또는 다른 실제기기의게임OCR/터치 및 성능은 미검증입니다.

## 재빌드

1.1.2.77의classes3.dex를단독APK로apktool2.12.1로분해합니다.
2.Android35플랫폼으로GeometryRows.java/CaptureFreshness.java를Java11타겟으로컴파일합니다.
  MacroService는컴파일용대역으로만제공합니다. D8 min-api30에는이두helper와
  GeometryRows$*.class만입력하며MacroService대역은APK에절대넣지않습니다.
3.D8출력을apktool로분해해helper들만복사하고connect.py를실행합니다.
4.apktool b -na -api30으로조립하고package.py BASE_APK CLASSES3_DEX UNSIGNED_APK를
  실행합니다. zipalign -P16 후기존릴리스키로서명합니다.
5.최종APK를재분해해field-linkage.py검사를실행하고, 모든기존클래스중변경이
  MacroService$4/$4$1및MainActivity/ReleaseInfo버전2개뿐인지검사합니다.
  새클래스는GeometryRows/CaptureFreshness및그합성클래스만허용합니다.
6.테스트JAR에는OptReframe으로Engine/SkillSlotTimer/ScreenGeometry/두helper만
  추출합니다. tests의Android대역과OptimizationTest를컴파일해실행하고
  기존EngineScrollTest도해당JAR로실행합니다.

서명키·비밀번호·APK임시변환물·사용자로그는유지보수소스에포함하지않습니다.
