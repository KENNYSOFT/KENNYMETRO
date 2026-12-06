package kr.kennysoft.kennymetro.domain

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kr.kennysoft.kennymetro.TestLines
import kr.kennysoft.kennymetro.config.LineConfig
import kr.kennysoft.kennymetro.config.MetroProperties
import kr.kennysoft.kennymetro.config.TrainKindConfig

class LineCatalogTest : FreeSpec({

    "프리셋이 가리키는 노선이 모두 있다" {
        // given - 프리셋은 처음 방문한 브라우저가 보여줄 목록이라 하나라도 없으면 화면이 빈다.
        val catalog = TestLines.catalog
        val slugs = catalog.all().map { it.slug }

        // when & then
        catalog.preset() shouldBe listOf("shinbundang", "line2", "line9", "suinbundang", "everline")
        slugs shouldContainAll catalog.preset()
    }

    "지선 뷰는 같은 API 노선을 나눠 쓴다" {
        // given - 1호선은 구로에서 갈려 뷰가 둘이지만 API 는 "1호선" 하나로 전체를 준다.
        val gyeongin = TestLines.bySlug("line1-gyeongin")
        val gyeongbu = TestLines.bySlug("line1-gyeongbu")

        // when & then
        gyeongin.apiName shouldBe "1호선"
        gyeongbu.cacheKey shouldBe gyeongin.cacheKey
        // 갈리는 지점부터는 역이 달라야 뷰를 나눈 뜻이 있다.
        gyeongin.indexOf("인천").shouldNotBeNull()
        gyeongbu.indexOf("인천").shouldBeNull()
        gyeongbu.indexOf("신창").shouldNotBeNull()
    }

    "api-name 을 적지 않으면 노선 이름을 쓴다" {
        // given & when & then
        TestLines.line2.apiName shouldBe "2호선"
        TestLines.shinbundang.apiName shouldBe "신분당선"
    }

    "관심 구간을 역 순서와 반대로 적어도 받는다" {
        // given - 2호선 관심 구간은 강남에서 잠실인데 역 순서로는 잠실이 앞이다.
        val line2 = TestLines.line2

        // when & then
        line2.focusFrom shouldBe line2.indexOf("잠실")
        line2.focusTo shouldBe line2.indexOf("강남")
    }

    "편성번호를 차수로 옮긴다" {
        // given
        val fleet = TestLines.shinbundang.fleet.shouldNotBeNull()

        // when & then - 경계값을 각각 본다.
        fleet.labelFor("1") shouldBe "1차분"
        fleet.labelFor("12") shouldBe "1차분"
        fleet.labelFor("13") shouldBe "2차분"
        fleet.labelFor("20") shouldBe "2차분"
        fleet.labelFor("21") shouldBe "3차분"
        fleet.labelFor("23") shouldBe "3차분"
    }

    "편성 범위를 벗어나거나 숫자가 아니면 차수가 없다" {
        // given - 편성 범위 밖의 값과 숫자가 아닌 값.
        val fleet = TestLines.shinbundang.fleet.shouldNotBeNull()

        // when & then
        fleet.labelFor("24").shouldBeNull()
        fleet.labelFor("0").shouldBeNull()
        fleet.labelFor("2495").shouldBeNull()
        fleet.labelFor("A1").shouldBeNull()
    }

    "차수 출처가 없는 노선에는 차수가 없다" {
        // given & when & then - 용인 에버라인도 열차번호가 편성번호지만 차수를 나눌 출처가 없다.
        TestLines.line2.fleet.shouldBeNull()
        TestLines.everline.fleet.shouldBeNull()
    }

    "편성번호를 주는 노선은 차호로 적고 나머지는 운행번호 그대로 적는다" {
        // given & when & then - 신분당선의 23 은 편성번호 D23 이다. D023 은 6호차 차량번호라 쓰지 않는다.
        TestLines.shinbundang.displayTrainNo("1") shouldBe "D01"
        TestLines.shinbundang.displayTrainNo("23") shouldBe "D23"
        TestLines.everline.displayTrainNo("1") shouldBe "Y101"
        TestLines.everline.displayTrainNo("30") shouldBe "Y130"
        // 다른 노선은 운행번호를 그대로 쓴다.
        TestLines.line2.displayTrainNo("2495") shouldBe "2495"
        TestLines.bySlug("airport").displayTrainNo("A1027") shouldBe "A1027"
    }

    "환승 노선 색의 키가 온전히 들어온다" {
        // given - Spring 의 relaxed binding 은 맵 키에서 한글을 떼어낸다. 키를 대괄호로
        // 감싸지 않으면 1호선과 인천 1호선이 둘 다 "1" 로 뭉개져 색이 뒤바뀐다.
        val colors = TestLines.catalog.transferColors()

        // when & then - 옛 API 이름 키와 새 표시 이름 키가 함께 있어야 한다.
        colors.keys.shouldContainAll("1호선", "인천1호선", "인천 1호선")
        colors["1호선"] shouldNotBe colors["인천 1호선"]
        // 뭉개진 키끼리는 나중에 적은 색이 앞의 것을 덮어 수가 준다.
        colors.size shouldBeGreaterThanOrEqual 20
    }

    "환승 대상 이름으로 우리 뷰를 찾는다" {
        // given - 환승 표는 지선 뷰를 모르고 노선 이름으로 적는다. 지선은 괄호 없이 적고, 방면을 괄호로 덧붙이기도 한다.
        val catalog = TestLines.catalog

        // when & then
        catalog.viewsNamed("1호선").map { it.slug } shouldBe listOf("line1-gyeongin", "line1-gyeongbu", "line1-gwangmyeong")
        catalog.viewsNamed("1호선 광명셔틀").map { it.slug } shouldBe listOf("line1-gwangmyeong")
        catalog.viewsNamed("2호선 신정지선").map { it.slug } shouldBe listOf("line2-sinjeong")
        catalog.viewsNamed("5호선 (방화 방면)").map { it.slug } shouldBe listOf("line5-hanam", "line5-macheon")
        catalog.viewsNamed("인천1호선").map { it.slug } shouldBe listOf("incheon1")
        catalog.viewsNamed("인천 1호선").map { it.slug } shouldBe listOf("incheon1")
        // 환승 표는 띄어 쓴 "김포 골드라인" 으로 적지만 API 이름은 "김포골드라인" 이다.
        catalog.viewsNamed("김포 골드라인").map { it.slug } shouldBe listOf("gimpo-goldline")
        catalog.viewsNamed("김포골드라인").map { it.slug } shouldBe listOf("gimpo-goldline")
        catalog.viewsNamed("의정부경전철").map { it.slug } shouldBe listOf("uijeongbu-lrt")
        catalog.viewsNamed("의정부 경전철").map { it.slug } shouldBe listOf("uijeongbu-lrt")
        // 화면 이름에 가운뎃점이 들어가도 지선 뷰의 괄호 부기를 떼고 함께 찾는다.
        catalog.viewsNamed("경의중앙선").map { it.slug } shouldBe listOf("gyeongui", "gyeongui-seoul")
        catalog.viewsNamed("경의·중앙선").map { it.slug } shouldBe listOf("gyeongui", "gyeongui-seoul")
        catalog.viewsNamed("수인분당선").map { it.slug } shouldBe listOf("suinbundang")
        catalog.viewsNamed("수인·분당선").map { it.slug } shouldBe listOf("suinbundang")
        catalog.viewsNamed("용인경전철").map { it.slug } shouldBe listOf("everline")
        catalog.viewsNamed("용인 에버라인").map { it.slug } shouldBe listOf("everline")
    }

    "화면 이름과 API 이름을 따로 둔다" {
        // given & when & then - 화면과 환승 표는 나무위키 표기를 쓰고, API 는 API 이름을 쓴다.
        TestLines.bySlug("gyeongui").name shouldBe "경의·중앙선"
        TestLines.bySlug("gyeongui").apiName shouldBe "경의중앙선"
        TestLines.bySlug("gyeongui-seoul").name shouldBe "경의·중앙선 (서울역)"
        TestLines.bySlug("suinbundang").name shouldBe "수인·분당선"
        TestLines.bySlug("suinbundang").apiName shouldBe "수인분당선"
        TestLines.everline.name shouldBe "용인 에버라인"
        TestLines.everline.apiName shouldBe "용인경전철"
        TestLines.bySlug("incheon1").name shouldBe "인천 1호선"
        TestLines.bySlug("incheon1").apiName shouldBe "인천1호선"
        TestLines.bySlug("incheon2").name shouldBe "인천 2호선"
        TestLines.bySlug("incheon2").apiName shouldBe "인천2호선"
        TestLines.bySlug("gimpo-goldline").name shouldBe "김포 골드라인"
        TestLines.bySlug("gimpo-goldline").apiName shouldBe "김포골드라인"
        TestLines.bySlug("uijeongbu-lrt").name shouldBe "의정부 경전철"
        TestLines.bySlug("uijeongbu-lrt").apiName shouldBe "의정부경전철"
    }

    "노선마다 이름이 다른 환승역을 같은 역으로 본다" {
        // given - 4호선의 총신대입구와 7호선의 이수는 한 역이다. 모르면 두 노선 사이의 환승 문이 대조에 걸린다.
        val catalog = TestLines.catalog

        // when & then
        catalog.sameStations("이수") shouldBe setOf("이수", "총신대입구")
        catalog.sameStations("총신대입구") shouldBe setOf("총신대입구", "이수")
        catalog.sameStations("강남") shouldBe setOf("강남")
    }

    "환승 파일 이름을 적지 않으면 slug 를 쓴다" {
        // given & when & then - 지선 뷰만 원본 문서를 따라 파일을 나눠 쓴다.
        TestLines.bySlug("line1-gyeongbu").transferFile shouldBe "line1"
        TestLines.line2.transferFile shouldBe "line2"
    }

    "노선에 없는 역을 주요 역으로 가리키면 기동이 실패한다" {
        // given - 역명 오타가 화면에서 조용히 사라지는 대신 여기서 드러나야 한다.
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                    keyStations = listOf("없는역"),
                )
            )
        )

        // when
        val error = shouldThrow<IllegalStateException> { LineCatalog(broken) }

        // then - 무엇이 틀렸는지 알려야 한다.
        error.message shouldContain "없는역"
    }

    "한 방향으로만 지나는 역이 노선에 없으면 기동이 실패한다" {
        // given - 역명 오타로 조용히 빠지면 그 역의 환승 문이 열차가 오지 않는 칸에도 나온다.
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                    downOnly = listOf("없는역"),
                )
            )
        )

        // when
        val error = shouldThrow<IllegalStateException> { LineCatalog(broken) }

        // then - 어느 설정이 틀렸는지 알려야 한다.
        error.message shouldContain "down-only"
    }

    "열차가 다니지 않는 역이 노선에 없으면 기동이 실패한다" {
        // given - 역명 오타로 조용히 빠지면 흐리게 세울 역이 멀쩡한 역처럼 보이고 옆 역의 환승 문이 양쪽에 나온다.
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                    noService = listOf("없는역"),
                )
            )
        )

        // when
        val error = shouldThrow<IllegalStateException> { LineCatalog(broken) }

        // then - 어느 설정이 틀렸는지 알려야 한다.
        error.message shouldContain "no-service"
    }

    "다른 노선 열차의 번호 머리가 비어 있으면 기동이 실패한다" {
        // given - 빈 머리는 모든 번호에 맞는다. 조용히 넘어가면 그 노선의 열차가 통째로 사라진다.
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                    foreignTrainPrefixes = listOf(""),
                )
            )
        )

        // when
        val error = shouldThrow<IllegalArgumentException> { LineCatalog(broken) }

        // then - 어느 설정이 틀렸는지 알려야 한다.
        error.message shouldContain "foreign-train-prefixes"
    }

    "시간표로 그릴 열차의 시발역이나 종착역이 노선에 없으면 기동이 실패한다" {
        // given - 역명 오타로 조용히 빠지면 시간표로 그리려던 열차가 하나도 나오지 않는다.
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                    scheduledTerminals = listOf("없는역"),
                )
            ),
            timetableLines = mapOf("테스트선" to "01호선"),
        )

        // when
        val error = shouldThrow<IllegalStateException> { LineCatalog(broken) }

        // then - 어느 설정이 틀렸는지 알려야 한다.
        error.message shouldContain "scheduled-terminals"
    }

    "역별 시간표가 없는 노선에 시간표로 그릴 열차를 적으면 기동이 실패한다" {
        // given - 시간표를 부르지 않는 노선이라 적어 둔 열차가 하나도 나오지 않는다.
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                    scheduledTerminals = listOf("가"),
                )
            )
        )

        // when
        val error = shouldThrow<IllegalArgumentException> { LineCatalog(broken) }

        // then - 어느 설정이 틀렸는지 알려야 한다.
        error.message shouldContain "scheduled-terminals"
    }

    "대괄호를 빠뜨려 키가 지워진 역명 치환은 기동이 실패한다" {
        // given - relaxed binding 이 한글 키를 지우면 빈 키가 된다. 조용히 넘어가면 그 역의 열차가 사라진다.
        val broken = MetroProperties(
            lines = listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                )
            ),
            stationAliases = mapOf("" to "가"),
        )

        // when
        val error = shouldThrow<IllegalArgumentException> { LineCatalog(broken) }

        // then - 무엇을 고칠지 알려야 한다.
        error.message shouldContain "대괄호"
    }

    "평소 종착역을 적지 않은 순환선은 기동이 실패한다" {
        // given - 적지 않으면 목록의 양 끝을 쓰는데, 순환선의 양 끝은 목록을 끊은 자리라 열차 대부분이 단축으로 칠해진다.
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    circular = true,
                    upLabel = "외선",
                    downLabel = "내선",
                    stations = listOf("가", "나", "다"),
                )
            )
        )

        // when
        val error = shouldThrow<IllegalArgumentException> { LineCatalog(broken) }

        // then - 무엇을 적어야 하는지 알려야 한다.
        error.message shouldContain "termini"
    }

    "시간표가 있다고 적은 노선이 서울시 API 로 받는 노선이 아니면 기동이 실패한다" {
        // given - api-name 과 어긋나 조용히 빠지면 그 노선은 종착역이 어긋나도 시간표를 보지 않는다.
        val broken = MetroProperties(
            lines = listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                )
            ),
            timetableLines = mapOf("테스트" to "01호선"),
        )

        // when
        val error = shouldThrow<IllegalArgumentException> { LineCatalog(broken) }

        // then - 어느 설정이 틀렸는지 알려야 한다.
        error.message shouldContain "timetable-lines"
    }

    "역이 중복되면 기동이 실패한다" {
        // given
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나", "가"),
                )
            )
        )

        // when & then
        shouldThrow<IllegalArgumentException> { LineCatalog(broken) }
    }

    "노선의 direct-at 이 train-kinds 에 없는 종류를 가리키면 기동이 실패한다" {
        // given - 화면은 열차의 kind 를 train-kinds 의 색으로 그린다. 이름이 어긋나면 그 열차가 보통 열차로 보인다.
        val broken = MetroProperties(
            lines = listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나"),
                    directAt = mapOf("9" to "ITX청춘"),
                )
            ),
            trainKinds = mapOf("ITX-청춘" to TrainKindConfig(color = "#8dc63f", separateTicket = true, note = "설명")),
        )

        // when
        val error = shouldThrow<IllegalArgumentException> { LineCatalog(broken) }

        // then - 어느 설정이 틀렸는지 알려야 한다.
        error.message shouldContain "direct-at"
    }

    "열차 종류의 색이 #rrggbb 가 아니거나 승차권을 따로 끊는 종류에 범례 설명이 없으면 기동이 실패한다" {
        // given - 화면은 바탕색의 밝기로 글자색을 정하고, 승차권을 따로 끊는 열차는 범례의 설명으로 알린다.
        fun catalogWith(kind: TrainKindConfig) = LineCatalog(
            MetroProperties(
                lines = listOf(
                    LineConfig(
                        slug = "test",
                        name = "테스트선",
                        color = "#000000",
                        source = LineSource.SEOUL,
                        upLabel = "위",
                        downLabel = "아래",
                        stations = listOf("가", "나"),
                    )
                ),
                trainKinds = mapOf("직통" to kind),
            )
        )

        // when & then
        shouldThrow<IllegalArgumentException> { catalogWith(TrainKindConfig(color = "orange")) }.message shouldContain "#rrggbb"
        shouldThrow<IllegalArgumentException> { catalogWith(TrainKindConfig(color = "#f7941d", separateTicket = true)) }
            .message shouldContain "note"
    }

    "목록 중간의 역에서 up 쪽으로 빠지는 목록 밖 종착역을 노선에 싣는다" {
        // given - 경춘선 광운대행은 춘천 쪽에서 올라와 상봉에 선 뒤 망우선으로 빠진다. 화면이 곁가지 선을 상봉 위로 긋는다.
        val gyeongchun = TestLines.bySlug("gyeongchun")
        val gyeongbu = TestLines.bySlug("line1-gyeongbu")

        // when & then - 서동탄행은 병점에서 아래로 빠진다.
        gyeongchun.anchors["광운대"]?.index shouldBe gyeongchun.indexOf("상봉")
        gyeongchun.upAnchors shouldBe setOf("광운대")
        gyeongbu.upAnchors.shouldBeEmpty()
    }

    "beyond-up 에 beyond 에 없는 종착역을 적으면 기동이 실패한다" {
        // given - 곁가지 선을 위로 그을 종착역이다. 오타로 빠지면 선이 반대쪽으로 그어진다.
        val broken = MetroProperties(
            listOf(
                LineConfig(
                    slug = "test",
                    name = "테스트선",
                    color = "#000000",
                    source = LineSource.SEOUL,
                    upLabel = "위",
                    downLabel = "아래",
                    stations = listOf("가", "나", "다"),
                    beyond = mapOf("라" to "나"),
                    beyondUp = listOf("마"),
                )
            )
        )

        // when
        val error = shouldThrow<IllegalArgumentException> { LineCatalog(broken) }

        // then - 어느 설정이 틀렸는지 알려야 한다.
        error.message shouldContain "beyond-up"
    }
})
