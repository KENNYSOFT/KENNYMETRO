package kr.kennysoft.kennymetro.config

import kr.kennysoft.kennymetro.domain.LineSource
import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * `lines.yml` 의 노선 정의.
 *
 * <p>
 * 역 목록이 175개라 코드에 박지 않고 설정으로 뺐다. 여기 담긴 값은 원본일 뿐이고
 * 검증과 인덱스 계산은 `LineCatalog` 가 기동 시 한 번 한다.
 */
@ConfigurationProperties(prefix = "metro")
data class MetroProperties(
    val lines: List<LineConfig>,
    /**
     * 처음 방문한 브라우저에 보여줄 노선과 그 순서.
     *
     * <p>
     * 노선을 다 담고 나면 무엇을 보여줄지 정해야 하는데, 그것은 사람마다 다르고 서버에
     * 계정을 두지 않으므로(DESIGN.md 1.3) 브라우저가 기억한다. 여기 값은 그 브라우저가
     * 아직 아무것도 고르지 않았을 때의 출발점이다. 각 노선의 관심 구간과 주요 역도 같은
     * 뜻의 기본값이다.
     */
    val preset: List<String> = emptyList(),
    /** 환승 대상 노선의 색. 우리가 담지 않는 노선까지 들어 있어 노선 정의와 따로 둔다. */
    val transferColors: Map<String, String> = emptyMap(),
    /**
     * 실시간 API 가 우리와 이름부터 다르게 적는 역. 키가 API 쪽, 값이 우리 목록의 표기다.
     * 괄호 부기와 2호선 꼬리말은 여기 적지 않아도 떼어진다(`StationNames`).
     */
    val stationAliases: Map<String, String> = emptyMap(),
    /**
     * 노선마다 이름이 다른 환승역. 4호선은 총신대입구, 7호선은 이수라고 부른다. 환승 문을
     * 대조할 때 같은 역으로 본다.
     */
    val transferNames: Map<String, String> = emptyMap(),
    /**
     * 서울시 역별 시간표가 있는 노선. 키가 실시간 API 의 노선명(`api-name`), 값이 시간표 API 의
     * 노선 표기(`03호선`)다. 여기 없는 노선은 종착역이 의심스러워도 시간표를 부르지 않는다.
     */
    val timetableLines: Map<String, String> = emptyMap(),
    /**
     * 열차에 붙이는 종류. 키가 화면에 적는 이름이다(급행, ITX-청춘, 직통). 실시간 위치의 `directAt` 값이 어느
     * 종류인지는 아래 `directAt` 과 노선의 `directAt` 이 정한다.
     */
    val trainKinds: Map<String, TrainKindConfig> = emptyMap(),
    /**
     * `directAt` 값과 그 값이 뜻하는 열차 종류. 노선이 같은 값을 적으면 노선 것을 쓴다. 기본은 1 이 급행이다.
     */
    val directAt: Map<String, String> = emptyMap(),
)

data class TrainKindConfig(
    /** 화면이 그 종류의 표시와 칩 테두리에 쓰는 색. `#rrggbb` 다. */
    val color: String,
    /**
     * 승차권을 따로 끊는 열차인지. ITX-청춘과 공항철도 직통이 그렇다. 화면은 이 열차에 단축이나 연장 색을 칠하지
     * 않고 그 종류의 색으로 테두리를 두른다(DESIGN.md 1.6).
     */
    val separateTicket: Boolean = false,
    /** 범례에 적는 설명. 승차권을 따로 끊는 열차에만 적는다. */
    val note: String? = null,
)

data class LineConfig(
    val slug: String,
    val name: String,
    /** 실시간 API 에 넘길 노선명. 표시 이름과 같으면 적지 않는다. */
    val apiName: String? = null,
    val color: String,
    val source: LineSource,
    /** 순환선은 종착역으로 방향을 정할 수 없어 `updnLine` 을 그대로 쓴다. 2호선만 해당한다. */
    val circular: Boolean = false,
    /**
     * `updnLine` 0(상행)이 역 목록의 뒤쪽을 가리키는 노선. 대부분 0 이 앞쪽이고, 우이신설선과
     * 2호선 신정지선은 반대로 온다. 2호선 순환선도 0 이 내선이라 역 순서가 커지는 쪽이다.
     */
    val updnLineReversed: Boolean = false,
    /** `updnLine` 0 과 1 에 붙일 이름. 화면에서 up 이 왼쪽이다. */
    val upLabel: String,
    val downLabel: String,
    val stations: List<String>,
    /** [시작역, 끝역]. 화면이 기본으로 보여줄 구간이고 비어 있으면 전 구간이다. */
    val focus: List<String> = emptyList(),
    val keyStations: List<String> = emptyList(),
    /** 편성번호로 차량을 특정할 수 있는 노선에만 있다. */
    val fleet: FleetConfig? = null,
    /** 열차번호가 편성번호인 노선의 표기 규칙. 신분당선과 용인 에버라인만 있다. */
    val trainNo: TrainNoConfig? = null,
    /** 이 노선 열차가 평소 가는 종착역. 비어 있으면 역 목록의 양 끝이다. 순환선은 반드시 적는다. */
    val termini: List<String> = emptyList(),
    /**
     * 어느 뷰의 목록에도 없는 종착역과, 그 열차가 이 뷰를 떠나는 역. 1호선 서동탄행은
     * 병점에서 갈라진다. 형제 뷰에 있는 종착역은 적지 않아도 저절로 계산된다.
     */
    val beyond: Map<String, String> = emptyMap(),
    /**
     * `beyond` 가운데 목록 중간의 역에서 up 쪽으로 빠지는 종착역. 화면은 그 분기역의 곁가지 선을 역 위로 긋고,
     * 적지 않은 종착역은 역 아래로 긋는다. 경춘선 광운대행은 춘천 쪽에서 올라와 상봉에서 망우선으로 빠진다.
     */
    val beyondUp: List<String> = emptyList(),
    /**
     * 열차가 down 쪽으로만 지나는 역. 6호선 응암 순환 구간이 한 방향으로만 돈다. 방면 없이 적힌
     * 환승 문을 화면의 어느 칸에 둘지 정하는 데 쓴다.
     */
    val downOnly: List<String> = emptyList(),
    /**
     * 열차가 서지도 지나지도 않는 역. GTX-A 삼성역이 열리지 않아 서울역과 수서 사이로 열차가
     * 다니지 않는다. 끊긴 두 구간을 한 줄로 세우려고 목록에 두고, 화면은 흐리게 세운다.
     */
    val noService: List<String> = emptyList(),
    /**
     * 실시간 위치에 섞여 오는 다른 노선 열차의 번호 머리. 이 번호로 시작하는 열차는 이 뷰에 그리지
     * 않는다. 수인·분당선 응답에 같은 선로를 쓰는 4호선 열차(4000번대)가 섞여 온다(DESIGN.md 2.2.1).
     */
    val foreignTrainPrefixes: List<String> = emptyList(),
    /**
     * 실시간 위치가 빠지는 구간이 있어 역별 시간표로 자리를 계산해 그리는 열차의 시발역이나 종착역. 시간표에서
     * 이 역에서 출발하거나 이 역에서 끝나는 운행을 이 뷰의 역마다 따라간다. 광명셔틀은 금천구청과 광명
     * 사이에서 실시간 위치에 오지 않는다(DESIGN.md 2.2.3).
     */
    val scheduledTerminals: List<String> = emptyList(),
    /**
     * 이 노선에서 `directAt` 값이 뜻하는 열차 종류. 적지 않은 값은 `MetroProperties.directAt` 을 따른다. 공항철도는
     * 1 이 급행이 아니라 직통이고, 경춘선은 9 가 ITX-청춘이다(DESIGN.md 2.2).
     */
    val directAt: Map<String, String> = emptyMap(),
    /**
     * 환승 문 파일 이름(`transfer/<이름>-doors.csv`). 적지 않으면 slug 다. 지선마다 뷰를 둔
     * 노선은 원본 문서가 하나라 파일도 하나를 나눠 쓴다.
     */
    val transferFile: String? = null,
)

data class FleetConfig(
    /** 편성 범위를 옮겨 온 문서와 그 판. 위키는 계속 고쳐지므로 판까지 적는다. */
    val sourceDocument: String,
    val sourceRevision: String,
    val sourceUrl: String,
    val generations: List<FleetGenerationConfig>,
)

/**
 * 열차번호를 편성번호 표기로 바꾸는 규칙.
 *
 * <p>
 * 두 노선 모두 실시간 API 가 편성번호의 숫자만 준다. 신분당선의 1~23 은 편성번호 D01~D23 이고,
 * 용인 에버라인의 1~30 은 차호 Y101~Y130 이다(DESIGN.md 2.2, 2.4).
 */
data class TrainNoConfig(
    /** 편성번호 앞에 붙이는 글자. 신분당선은 D, 용인 에버라인은 Y 다. */
    val prefix: String,
    /** 열차번호에 더하는 수. 용인 에버라인은 백 자리에 1이 붙어 100 을 더한다. */
    val offset: Int = 0,
    /** 더한 수를 채울 자릿수. 신분당선은 2, 용인 에버라인은 3 이다. */
    val digits: Int,
)

data class FleetGenerationConfig(
    val label: String,
    val color: String,
    val from: Int,
    val to: Int,
    val note: String,
    /** 그 차수를 다루는 문단. 차수마다 따로 건다. */
    val url: String,
)
