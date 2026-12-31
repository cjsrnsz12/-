# 1.2.78 태블릿 화면 검사 최적화

검은 여백 검사에서 같은 행을 반복해서 읽는 Bitmap.getPixel 호출을 GeometryRows의 행 캐시로 대체했습니다. 불변 캡처에만 적용하고 스레드별25행/너비4096/최대400KiB로 제한합니다. 프레임 변경 시 데이터를 갱신하고 배열만 재사용하며 Bitmap은 약한 참조입니다. mutable/recycled/범위밖/너비초과/26번째 행은 기존 getPixel로 처리합니다. 조작창 마스킹, ScreenGeometry, OCR 해상도/주기/판정과 클릭은 그대로입니다.

캡처 작업 시작 시 CaptureFreshness가 destroyed/running/generation을 확인해 무효 프레임의 HardwareBuffer를 닫고 finally로 캡처 슬롯을 반환합니다. 정상 분석 및 기존 결과 단계의 세션·전경·영역·GestureGate 검사는 유지합니다. 사진/로그/전송/권한/음원은 변경하지 않았으며1.2.77 시작 오류 수정도 보존합니다.

최종 DEX의 실제 판정/helper를 JVM 변환해3090개 비교/수명/용량/오류 검사와 기존 시작·재입장17개 검사를 통과했습니다.2560×1600 여백 사례의 API 호출은 getPixel9254회에서 getPixels25회로 감소했고 같은 영역/좌표가 나왔습니다. 실제 기기 속도·배터리·발열 측정 결과는 아닙니다. 전체281클래스/필드접근4743개 연결검사0오류, 최종DEX재분해 비교, 기존서명·16KB ZIP정렬·manifest1.2.78/code99·ZIP/리소스/다른DEX 보존을 검증했습니다. 실제S7 게임OCR·터치는 미검증입니다. maintenance/optimization 참조.

