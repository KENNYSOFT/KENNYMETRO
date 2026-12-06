package kr.kennysoft.kennymetro.domain

/**
 * 실시간 위치를 어디서 받는지.
 *
 * 서울시 API 는 인증키당 하루 1,000회 제한이 있고 용인 에버라인은 제한이 없다. 예산 계산이
 * 갈리므로 소스를 노선의 속성으로 둔다.
 */
enum class LineSource {
    SEOUL,
    EVERLINE,

    /**
     * 실시간 위치를 받을 곳이 없다. 역과 환승 문만 보이고 화면은 열차 자리에 추후 지원 예정이라고
     * 적는다. 인천 1호선과 인천 2호선은 서울시 API 에 없고 인천교통공사도 실시간 위치를 내지 않는다.
     */
    NONE,
}

/**
 * 노선과 그 역 순서.
 *
 * <p>
 * 역 순서를 아는 것이 방향 판정의 근거다. 실시간 API 의 `updnLine` 은 종착역에서 회차를
 * 기다리는 열차에서 진행 방향과 어긋나므로, 현재역과 종착역의 자리를 견주어 방향을 정한다.
 * 다만 순환선은 그 비교가 성립하지 않아 `updnLine` 을 그대로 쓴다.
 */
data class Line(
    val slug: String,
    val name: String,
    /**
     * 실시간 API 에 넘길 노선명.
     *
     * <p>
     * 화면에 세우는 이름과 가르는 것은 분기 때문이다. 1호선은 구로에서 인천과 신창으로
     * 갈려 역을 한 줄로 세울 수 없어 계통마다 뷰를 따로 두는데, API 는 그것을 구분하지
     * 않고 "1호선" 하나로 전체 열차를 준다. 이 값이 같은 뷰끼리는 받아 온 것을 나눠 쓴다.
     */
    val apiName: String,
    /**
     * 서울시 역별 시간표에 이 노선이 적힌 이름(`03호선`). 시간표가 없는 노선이면 null 이다.
     *
     * <p>
     * 종착역을 믿을 수 없는 열차를 이 시간표로 다시 본다(DESIGN.md 2.2.2). 1~9호선에만 있다.
     */
    val timetableLine: String?,
    val color: String,
    val source: LineSource,
    val circular: Boolean,
    /**
     * `updnLine` 0(상행)이 역 목록의 뒤쪽을 가리키는지.
     *
     * <p>
     * 대부분의 노선은 0 이 목록의 앞쪽이다. 우이신설선과 2호선 신정지선은 0 이 뒤쪽(신설동,
     * 까치산)으로 오고, 2호선 순환선은 0 이 내선이라 역 순서가 커지는 쪽이다.
     */
    val updnLineReversed: Boolean,
    val upLabel: String,
    val downLabel: String,
    val stations: List<String>,
    /** 화면이 기본으로 보여줄 구간. 전 구간이면 null. */
    val focusFrom: Int?,
    val focusTo: Int?,
    val keyStations: List<String>,
    val fleet: Fleet?,
    /**
     * 열차번호를 편성번호로 적는 규칙. 신분당선과 용인 에버라인만 있다.
     */
    val trainNoFormat: TrainNoFormat?,
    /**
     * 이 노선 열차가 평소 가는 종착역. 여기 없는 목록 안의 종착역은 그 사이면 단축, 바깥이면
     * 연장이다. 수인·분당선은 왕십리가 평소 종착이라 청량리행이 연장으로 잡힌다. 순환선은 바깥이
     * 없어 여기 없는 종착역이 모두 단축이다.
     */
    val termini: Set<String>,
    /**
     * 목록에 없는 종착역이 이 뷰에서 닿는 자리.
     *
     * <p>
     * 1호선 경인 뷰에서 신창행은 구로까지 같은 선로를 달린다. 그 열차를 버리면 종각에서
     * 영등포로 가려는 사람이 탈 수 있는 열차의 절반을 못 본다. 그래서 갈라지는 역을 종착처럼
     * 두고 방향을 정한다. 형제 뷰(같은 API 노선)의 역에서 저절로 계산되고, 어느 뷰에도 없는
     * 종착역(서동탄)은 lines.yml 의 beyond 로 적는다.
     */
    val anchors: Map<String, Destination>,
    /**
     * `anchors` 가운데 lines.yml 의 beyond-up 으로 적은, 목록 중간의 역에서 up 쪽으로 빠지는 종착역.
     *
     * <p>
     * 화면은 분기역의 곁가지 선을 이 종착역이면 역 위로, 나머지는 역 아래로 긋는다. 경춘선 광운대행은 춘천 쪽에서
     * 올라와 상봉에 선 뒤 망우선으로 빠진다.
     */
    val upAnchors: Set<String>,
    /**
     * 열차가 down 쪽으로만 지나는 역.
     *
     * <p>
     * 6호선 응암 순환 구간(역촌에서 구산까지)은 한 방향으로만 돌고, 이 목록 순서로 세우면 그
     * 방향이 down 이다. 원문이 방면 없이 적은 환승 문(불광, 연신내)을 이 역들에서는 화면의 오른쪽
     * 칸에만 둔다. 방면 없는 줄은 보통 양쪽에 두지만 이 역에는 왼쪽으로 가는 열차가 들어오지 않는다.
     */
    val downOnly: Set<String>,
    /**
     * 열차가 서지도 지나지도 않는 역.
     *
     * <p>
     * GTX-A 삼성역이 열리지 않아 운정중앙에서 서울역까지와 수서에서 동탄까지가 따로 다닌다. 두
     * 구간을 한 줄로 세우려고 목록에 두고 화면은 흐리게 세운다. 그 바로 옆 역(서울역, 수서)은 한쪽
     * 구간의 끝이라 목록의 끝 역처럼 열차가 한쪽에서만 들어온다.
     */
    val noService: Set<String>,
    /**
     * 실시간 위치에 섞여 오는 다른 노선 열차의 번호 머리.
     *
     * <p>
     * 수인·분당선은 한대앞에서 오이도까지 4호선과 선로를 같이 쓰고, 그 구간의 오이도행 4호선 열차가
     * 수인·분당선 응답에 노선 코드와 역 코드까지 수인·분당선 것으로 온다. 번호로만 알아볼 수 있다
     * (DESIGN.md 2.2.1). 같은 열차는 4호선 뷰가 보여 준다.
     */
    val foreignTrainPrefixes: List<String>,
    /**
     * 실시간 위치가 빠지는 구간이 있어 역별 시간표로 자리를 계산해 그리는 열차의 시발역이나 종착역.
     *
     * <p>
     * 광명과 영등포를 오가는 1호선 셔틀은 영등포와 금천구청 사이에서만 실시간 위치에 오고, 금천구청과
     * 광명 사이를 달리거나 광명에서 기다리는 동안에는 오지 않는다. 이 뷰의 역마다 시간표를 받아 광명에서
     * 출발하거나 광명에서 끝나는 운행을 따라가고, 실시간 위치에 그 열차가 있으면 그것을 쓴다. 화면은
     * 시간표로 그린 열차라고 적는다(DESIGN.md 2.2.3).
     */
    val scheduledTerminals: Set<String>,
    /**
     * 실시간 위치의 `directAt` 값과 그 값이 뜻하는 열차 종류(lines.yml 의 train-kinds 이름).
     *
     * <p>
     * 같은 값이 노선마다 다른 열차를 가리킨다. 9호선, 1호선, 경의·중앙선은 1 이 급행이지만 공항철도는 1 이
     * 승차권을 따로 끊는 직통이고, 경춘선은 ITX-청춘이 9 로 온다(DESIGN.md 2.2). 여기 없는 값은 보통 열차다.
     */
    val kindsByDirectAt: Map<String, String>,
    /** 환승 문 파일 이름(`transfer/<이름>-doors.csv`). 지선마다 뷰를 둔 노선은 한 파일을 나눠 쓴다. */
    val transferFile: String,
) {

    /** 실시간 위치를 공유하는 단위. 이 값이 같으면 호출도 캐시도 한 벌이다. */
    val cacheKey: String get() = "$source:$apiName"

    private val terminiIndices: List<Int> = termini.mapNotNull { indexOf(it) }

    /** 역이 노선에서 몇 번째인지. 모르는 역이면 null. */
    fun indexOf(station: String): Int? = stations.indexOf(station).takeIf { it >= 0 }

    /** 그 자리에 열차가 서는 역이 있는지. 목록 밖이거나 열차가 다니지 않는 역이면 false. */
    fun servedAt(index: Int): Boolean = index in stations.indices && stations[index] !in noService

    /** 다른 노선 열차라 이 뷰에 그리지 않는지. */
    fun isForeign(trainNo: String): Boolean = foreignTrainPrefixes.any { trainNo.startsWith(it) }

    /** 화면에 적을 열차 번호. 편성번호를 주는 노선만 `D23`, `Y129` 처럼 바꾼다. */
    fun displayTrainNo(trainNo: String): String = trainNoFormat?.labelFor(trainNo) ?: trainNo

    /** 실시간 위치의 `directAt` 값이 이 노선에서 뜻하는 열차 종류. 보통 열차면 null 이다. */
    fun kindOf(directAt: String): String? = kindsByDirectAt[directAt]

    /**
     * 열차가 그 자리에서 돌아갈 수 있는지. 목록의 끝, 열차가 다니지 않는 역의 바로 옆, 평소 종착역이다.
     * 그런 역에서 회차를 기다리는 열차는 `updnLine` 이 직전 운행의 값이라 종착역과 어긋나 있다.
     */
    fun turnsBackAt(index: Int): Boolean =
        !servedAt(index - 1) || !servedAt(index + 1) || stations[index] in termini

    /** `updnLine` 이 가리키는 쪽. */
    fun directionOf(updnLine: String): Direction {
        val up = if (updnLineReversed) "1" else "0"
        return if (updnLine == up) Direction.UP else Direction.DOWN
    }

    /** 그 종착역으로 가는 열차가 이 뷰에서 어디를 향하고 어떤 운행인지. 모르는 종착역이면 null. */
    fun destinationOf(name: String): Destination? {
        val own = indexOf(name) ?: return anchors[name]
        return Destination(own, serviceAt(own))
    }

    /** 목록 안의 역을 종착으로 하는 열차가 어떤 운행인지. */
    fun serviceAt(index: Int): ServiceKind {
        if (stations[index] in termini) return ServiceKind.NORMAL
        if (circular) return ServiceKind.SHORT
        return if (index < terminiIndices.min() || index > terminiIndices.max()) ServiceKind.EXTENSION else ServiceKind.SHORT
    }
}

/**
 * 열차가 그 뷰에서 어떻게 달리는지. 화면이 색으로 가른다.
 */
enum class ServiceKind {
    /** 평소 가는 종착역까지 간다. */
    NORMAL,

    /** 평소 종착역보다 먼저 끝난다. 타기 전에 알아야 한다. */
    SHORT,

    /** 평소 종착역을 지나 더 간다. 드물게 있는 운행이라 알아볼 수 있어야 한다. */
    EXTENSION,

    /** 이 뷰의 역을 지나다 다른 계통으로 갈라져 나간다. */
    BRANCH,
}

/** 종착역이 이 뷰의 몇 번째 역에 닿는지와 그 운행의 종류. */
data class Destination(val index: Int, val service: ServiceKind)

/**
 * 차수별 편성 범위가 알려진 노선의 도입 차수.
 *
 * <p>
 * 지금은 신분당선뿐이다. 회차 순간에도 열차번호가 유지되는 것으로 편성번호임을 확인했다
 * (DESIGN.md 2.2). 용인 에버라인도 열차번호가 편성번호지만 차수를 나눌 출처가 없다.
 */
data class Fleet(
    val sourceDocument: String,
    val sourceRevision: String,
    val sourceUrl: String,
    val generations: List<FleetGeneration>,
) {

    /** 그 열차가 몇 차분인지. 범위 밖이거나 숫자가 아니면 null. */
    fun labelFor(trainNo: String): String? {
        val no = trainNo.toIntOrNull() ?: return null
        return generations.find { no >= it.from && no <= it.to }?.label
    }
}

data class FleetGeneration(
    val label: String,
    val color: String,
    val from: Int,
    val to: Int,
    val note: String,
    val url: String,
)

/**
 * 열차번호를 편성번호 표기로 바꾸는 규칙.
 *
 * <p>
 * 신분당선의 열차번호 1~23 은 편성번호 D01~D23 이고, 용인 에버라인의 1~30 은 차호 Y101~Y130 이다.
 * 둘 다 실시간 API 가 편성번호의 숫자만 준다. D023 은 D23편성 6호차의 차량번호라 편성번호로
 * 쓰지 않는다.
 */
data class TrainNoFormat(
    val prefix: String,
    val offset: Int,
    val digits: Int,
) {

    /** 그 열차의 편성번호. 숫자가 아니면 원문을 그대로 둔다. */
    fun labelFor(trainNo: String): String {
        val no = trainNo.toIntOrNull() ?: return trainNo
        return prefix + (no + offset).toString().padStart(digits, '0')
    }
}
