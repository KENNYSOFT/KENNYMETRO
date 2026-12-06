package kr.kennysoft.kennymetro.domain

import io.kotest.core.spec.style.FreeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import kr.kennysoft.kennymetro.TestLines
import kr.kennysoft.kennymetro.seoul.TrainPositionDto

class TrainTest : FreeSpec({

    "종착역에 도착해 운행을 마치는 열차는 제외한다" {
        // given - 현재역과 종착역이 모두 정자인 열차. 다음 조회에서 목록에서 사라진다.
        val dto = position(current = "정자", terminal = "정자", updnLine = "1")

        // when
        val train = dto.toTrain(TestLines.shinbundang)

        // then
        train.shouldBeNull()
    }

    "종착역으로 방향을 정한다" {
        // given
        val toSinsa = position(current = "청계산입구", terminal = "신사", updnLine = "0")
        val toGwanggyo = position(current = "청계산입구", terminal = "광교", updnLine = "1")

        // when & then
        toSinsa.toTrain(TestLines.shinbundang)?.direction shouldBe Direction.UP
        toGwanggyo.toTrain(TestLines.shinbundang)?.direction shouldBe Direction.DOWN
    }

    "회차를 기다리는 열차도 종착역 쪽으로 판정한다" {
        // given - 광교에 있는데 종착이 신사다. updnLine 은 직전 운행의 값이라 하행으로 남아 있다.
        val dto = position(current = "광교", terminal = "신사", updnLine = "1")

        // when
        val train = dto.toTrain(TestLines.shinbundang)

        // then - updnLine 을 믿었다면 DOWN 이 되어 반대로 그려진다.
        train?.direction shouldBe Direction.UP
    }

    "6호선 순환 구간을 도는 열차는 응암으로 나오는 쪽으로 그린다" {
        // given - 순환 구간은 역촌에서 구산을 지나 응암으로 나와 새절로 간다. 새절에서 응암으로 드는 열차는 반대쪽이다.
        val line6 = TestLines.bySlug("line6")
        val inLoop = position(current = "불광", terminal = "응암", updnLine = "0")
        val entering = position(current = "새절", terminal = "응암", updnLine = "0")

        // when & then - 순환 구간 열차가 종착을 응암으로 달고 와도 오른쪽으로 가야 한다.
        inLoop.toTrain(line6)?.direction shouldBe Direction.DOWN
        entering.toTrain(line6)?.direction shouldBe Direction.UP
    }

    "노선 끝까지 가지 않는 열차를 가려낸다" {
        // given
        val shortTurn = position(current = "강남", terminal = "정자", updnLine = "1")
        val full = position(current = "강남", terminal = "광교", updnLine = "1")

        // when & then
        shortTurn.toTrain(TestLines.shinbundang)!!.service shouldBe ServiceKind.SHORT
        full.toTrain(TestLines.shinbundang)!!.service shouldBe ServiceKind.NORMAL
    }

    "노선에 없는 역이 오면 제외한다" {
        // given - 차량기지나 노선 정보가 낡았을 때.
        val dto = position(current = "없는역", terminal = "광교", updnLine = "1")

        // when & then
        dto.toTrain(TestLines.shinbundang).shouldBeNull()
    }

    "같은 선로를 쓰는 다른 노선 열차가 섞여 오면 제외한다" {
        // given - 4647 은 2026-10-31 20:16 에 수인·분당선 응답으로 온 오이도행 4호선 열차다. 수인·분당선은 한대앞에서
        // 오이도까지 4호선과 선로를 같이 쓴다. 수인·분당선 열차는 6000번대이고, 버스 파업 때 더한 임시 열차는
        // 코레일 시각표에 K9652 처럼 9000번대로 적혀 있다.
        val suinbundang = TestLines.bySlug("suinbundang")
        val line4Train = position(current = "초지", terminal = "오이도", updnLine = "1", trainNo = "4647")
        val own = position(current = "초지", terminal = "인천", updnLine = "1", trainNo = "6557")
        val extra = position(current = "송도", terminal = "오이도", updnLine = "0", trainNo = "9652")

        // when & then - 남길 번호가 아니라 뺄 번호를 적는다. 6000번대만 남기면 임시 열차가 사라진다.
        line4Train.toTrain(suinbundang).shouldBeNull()
        own.toTrain(suinbundang)?.trainNo shouldBe "6557"
        extra.toTrain(suinbundang)?.trainNo shouldBe "9652"
    }

    "막차와 급행 표시를 옮긴다" {
        // given
        val dto = position(current = "판교", terminal = "광교", updnLine = "1", lstcarAt = "1", directAt = "1")

        // when
        val train = dto.toTrain(TestLines.shinbundang)!!

        // then
        train.isLastTrain.shouldBeTrue()
        train.isExpress.shouldBeTrue()
        train.kind shouldBe "급행"
    }

    "편성번호를 주는 노선은 화면에 적을 차호를 함께 싣는다" {
        // given - 신분당선의 열차번호 23 은 편성번호 D23 이다.
        val dto = position(current = "판교", terminal = "광교", updnLine = "1", trainNo = "23")

        // when
        val train = dto.toTrain(TestLines.shinbundang)!!

        // then - 원래 값은 열차를 찾는 데 계속 쓰고, 화면은 차호를 읽는다.
        train.trainNo shouldBe "23"
        train.displayNo shouldBe "D23"
    }

    "열차 종류는 노선마다 directAt 값의 뜻을 따라 옮긴다" {
        // given - 9호선은 1 이 급행이지만 공항철도는 1 이 승차권을 따로 끊는 직통이다. 경춘선의 ITX-청춘은 9 로 온다.
        fun trainOf(slug: String, current: String, terminal: String, directAt: String) =
            position(current = current, terminal = terminal, updnLine = "1", directAt = directAt).toTrain(TestLines.bySlug(slug))!!
        val direct = trainOf("airport", "마곡나루", "인천공항2터미널", "1")

        // when & then
        trainOf("line9", "여의도", "중앙보훈병원", "1").kind shouldBe "급행"
        direct.kind shouldBe "직통"
        trainOf("airport", "마곡나루", "인천공항2터미널", "0").kind.shouldBeNull()
        trainOf("gyeongchun", "가평", "춘천", "9").kind shouldBe "ITX-청춘"
        trainOf("gyeongchun", "가평", "춘천", "0").kind.shouldBeNull()
        TestLines.catalog.trainKinds().getValue("ITX-청춘").separateTicket.shouldBeTrue()
        // 이전 화면은 isExpress 로 급행 표시를 붙인다. 그 값은 directAt 1 을 그대로 옮긴다.
        direct.isExpress.shouldBeTrue()
    }

    "진입, 도착, 출발을 옮기고 전역출발은 진입과 같은 자리에 둔다" {
        // given
        fun statusOf(trainSttus: String) =
            position(current = "판교", terminal = "광교", updnLine = "1", trainSttus = trainSttus).toTrain(TestLines.shinbundang)!!.status

        // when & then - 전역출발은 직전 역을 떠나 판교로 오는 중이다.
        statusOf("0") shouldBe TrainStatus.APPROACHING
        statusOf("1") shouldBe TrainStatus.STOPPED
        statusOf("2") shouldBe TrainStatus.DEPARTED
        statusOf("3") shouldBe TrainStatus.APPROACHING
    }

    "모르는 상태 값이면 비워 역에 선 것으로 그리게 한다" {
        // given
        val dto = position(current = "판교", terminal = "광교", updnLine = "1", trainSttus = "9")

        // when
        val train = dto.toTrain(TestLines.shinbundang)!!

        // then - 흐른 초와 구간 소요시간은 용인 에버라인만 준다.
        train.status.shouldBeNull()
        train.elapsedSeconds.shouldBeNull()
        train.segmentSeconds.shouldBeNull()
    }
})

private fun position(
    current: String,
    terminal: String,
    updnLine: String,
    lstcarAt: String = "0",
    directAt: String = "0",
    trainSttus: String = "1",
    trainNo: String = "1",
) = TrainPositionDto(
    subwayId = "1077",
    subwayNm = "신분당선",
    statnId = "1077000000",
    statnNm = current,
    trainNo = trainNo,
    statnTid = "1077000001",
    statnTnm = terminal,
    updnLine = updnLine,
    trainSttus = trainSttus,
    directAt = directAt,
    lstcarAt = lstcarAt,
    recptnDt = "2026-09-21 10:22:23",
)
