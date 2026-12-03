package com.cineasy.app

import org.junit.Assert.assertEquals
import org.junit.Test

class MatchTest {
    @Test fun esatto() = assertEquals(Match.Result.OK, Match.check(listOf("你好！"), "你好"))
    @Test fun omofoni() = assertEquals(Match.Result.OK, Match.check(listOf("他是我妈妈"), "她是我妈妈"))
    @Test fun quasi() = assertEquals(Match.Result.QUASI, Match.check(listOf("我们明天去"), "我们明天去中国"))
    @Test fun sbagliato() = assertEquals(Match.Result.NO, Match.check(listOf("谢谢"), "开门"))
    @Test fun alternative() = assertEquals(Match.Result.OK, Match.check(listOf("开们", "开门"), "开门"))
}
