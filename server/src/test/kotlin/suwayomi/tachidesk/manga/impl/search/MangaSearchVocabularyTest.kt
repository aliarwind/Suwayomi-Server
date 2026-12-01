package suwayomi.tachidesk.manga.impl.search

/*
 * Copyright (C) Contributors to the Suwayomi project
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/. */

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MangaSearchVocabularyTest {
    private val texts =
        listOf(
            "武田弘光 ツンデロ 新装版",
            "婊子 妓女 娼妇 百合 肉欲 傲慢 肉铠 全彩",
            "cos 服装 小孩 开大车",
            "fgo 玛修 fate grand order",
        )

    private val tags = setOf("婊子", "妓女", "娼妇", "百合", "肉欲", "傲慢", "肉铠", "开大车")

    @Test
    fun `filler glued to a known name is resolved to the name`() {
        val plan = MangaSearchVocabulary.plan("像武田弘光的画风", texts, tags)

        assertEquals(listOf("武田弘光"), plan.allTerms)
        assertEquals(emptyList(), plan.anyTerms)
        assertTrue(plan.droppedTerms.contains("画风"))
    }

    @Test
    fun `glued filler without the particle is still resolved`() {
        val plan = MangaSearchVocabulary.plan("像武田弘光", texts, tags)

        assertEquals(listOf("武田弘光"), plan.allTerms)
        assertEquals(emptyList(), plan.droppedTerms)
    }

    @Test
    fun `synonym list becomes an OR group of tags`() {
        val plan = MangaSearchVocabulary.plan("女主是妓女、娼妇、婊子", texts, tags)

        assertEquals(emptyList(), plan.allTerms)
        assertEquals(setOf("妓女", "娼妇", "婊子"), plan.anyTerms.toSet())
        assertTrue(plan.droppedTerms.contains("女主"))
    }

    @Test
    fun `unknown words do not empty the query`() {
        val plan = MangaSearchVocabulary.plan("傲慢的上位女", texts, tags)

        assertEquals(emptyList(), plan.allTerms)
        assertEquals(listOf("傲慢"), plan.anyTerms)
        assertTrue(plan.droppedTerms.contains("上位女"))
    }

    @Test
    fun `multiple genre tags are OR-ed`() {
        val plan = MangaSearchVocabulary.plan("肉欲的百合", texts, tags)

        assertEquals(emptyList(), plan.allTerms)
        assertEquals(setOf("肉欲", "百合"), plan.anyTerms.toSet())
    }

    @Test
    fun `known text terms and tags are combined`() {
        val plan = MangaSearchVocabulary.plan("fgo 玛修 婊子", texts, tags)

        assertEquals(setOf("fgo", "玛修"), plan.allTerms.toSet())
        assertEquals(listOf("婊子"), plan.anyTerms)
    }

    @Test
    fun `two character words are found inside the indexed text`() {
        val plan = MangaSearchVocabulary.plan("武田弘光", texts, tags)

        assertEquals(listOf("武田弘光"), plan.allTerms)
        assertEquals(emptyList(), plan.droppedTerms)
    }

    @Test
    fun `empty vocabulary degrades to plain AND`() {
        val plan = MangaSearchVocabulary.plan("fgo 玛修", emptyList(), emptySet())

        assertEquals(setOf("fgo", "玛修"), plan.allTerms.toSet())
        assertEquals(emptyList(), plan.anyTerms)
        assertEquals(emptyList(), plan.droppedTerms)
    }

    @Test
    fun `query of only unknown words falls back to the raw token`() {
        val plan = MangaSearchVocabulary.plan("画风", texts, tags)

        assertEquals(listOf("画风"), plan.allTerms)
        assertEquals(emptyList(), plan.droppedTerms)
    }

    @Test
    fun `blank query yields an empty plan`() {
        assertTrue(MangaSearchVocabulary.plan("", texts, tags).isEmpty)
        assertTrue(MangaSearchVocabulary.plan(null, texts, tags).isEmpty)
    }

    @Test
    fun `unknown word is resolved through its synonym group`() {
        val plan = MangaSearchVocabulary.plan("上位女", listOf("御姐 熟女 巨乳"), setOf("御姐", "熟女"))

        assertEquals(emptyList(), plan.textGroups)
        assertEquals(listOf("御姐"), plan.anyTerms)
        assertEquals(emptyList(), plan.droppedTerms)
    }

    @Test
    fun `synonyms are OR-ed inside one token group`() {
        val plan = MangaSearchVocabulary.plan("大奶", listOf("巨乳 大奶"), emptySet())

        assertEquals(listOf(listOf("大奶", "巨乳")), plan.textGroups)
    }

    @Test
    fun `synonyms are not used when the library does not contain them`() {
        val plan = MangaSearchVocabulary.plan("大奶", listOf("巨乳"), emptySet())

        assertEquals(listOf(listOf("巨乳")), plan.textGroups)
    }

    @Test
    fun `glued compound word is split into the words the library knows`() {
        val plan = MangaSearchVocabulary.plan("婊子人妻", listOf("婊子 巨乳 人妻"), emptySet())

        assertEquals(listOf(listOf("婊子"), listOf("人妻")), plan.textGroups)
        assertEquals(emptyList(), plan.droppedTerms)
    }

    @Test
    fun `glued compound of two tags is AND-ed instead of OR-ed`() {
        val plan =
            MangaSearchVocabulary.plan(
                "婊子人妻",
                listOf("婊子 巨乳 人妻"),
                setOf("婊子", "人妻", "巨乳"),
            )

        assertEquals(listOf(listOf("婊子"), listOf("人妻")), plan.textGroups)
        assertEquals(emptyList(), plan.anyTerms)
    }

    @Test
    fun `compound that cannot be fully covered falls back to the literal token`() {
        val plan = MangaSearchVocabulary.plan("婊子人妖", listOf("婊子 巨乳 人妻"), emptySet())

        assertEquals(listOf(listOf("婊子人妖")), plan.textGroups)
        assertEquals(emptyList(), plan.droppedTerms)
    }

    @Test
    fun `glued compound is split even when a longer prefix is also a known word`() {
        // greedy longest match picks 女子高中, then has to cover 生婊子 and gives up -> literal -> 0 hits
        val plan =
            MangaSearchVocabulary.plan(
                "女子高中生婊子",
                listOf("女子高中 女子高中生 婊子 女高中生"),
                setOf("婊子"),
            )

        assertEquals(
            listOf(listOf("女子高中生", "女高中生"), listOf("婊子")),
            plan.textGroups,
        )
        assertEquals(emptyList(), plan.anyTerms)
    }

    @Test
    fun `pieces of a glued compound get the synonym expansion of their token`() {
        val plan =
            MangaSearchVocabulary.plan(
                "女子高中生婊子",
                listOf("jk 女子高中生 婊子 碧池"),
                emptySet(),
            )

        assertEquals(
            setOf(setOf("女子高中生", "jk"), setOf("婊子", "碧池")),
            plan.textGroups.map { it.toSet() }.toSet(),
        )
    }

    @Test
    fun `the three jk-bitch wordings plan to the same concepts`() {
        val texts = listOf("jk 女子高中生 婊子 碧池")

        fun groups(query: String) = MangaSearchVocabulary.plan(query, texts, emptySet()).textGroups.map { it.toSet() }.toSet()

        assertEquals(groups("jk碧池"), groups("jk婊子"))
        assertEquals(groups("jk婊子"), groups("女子高中生婊子"))
    }

    @Test
    fun `a concept the library does not spell is resolved through the synonym table`() {
        // the library spells it "jk"/"女子高中"; the blind last character strip used to turn 女子高中生 into
        // the unrelated word 女子高中 and the synonym group was never consulted
        val plan = MangaSearchVocabulary.plan("女子高中生", listOf("jk 女子高中 婊子"), emptySet())

        assertEquals(listOf(listOf("jk", "女子高中")), plan.textGroups)
    }

    @Test
    fun `glued query with a synonym-only head is split into two concepts`() {
        val plan = MangaSearchVocabulary.plan("女子高中生婊子", listOf("jk 女子高中 婊子 碧池"), emptySet())

        assertEquals(
            setOf(setOf("jk", "女子高中"), setOf("婊子", "碧池")),
            plan.textGroups.map { it.toSet() }.toSet(),
        )
    }

    @Test
    fun `whore synonyms are one concept`() {
        val plan = MangaSearchVocabulary.plan("碧池", listOf("婊子 碧池 びっち"), emptySet())

        assertEquals(listOf(listOf("碧池", "婊子", "びっち")), plan.textGroups)
    }

    @Test
    fun `jk and its other spellings are one concept`() {
        assertTrue(
            MangaSearchAliases.aliasesOf("女子高中生").containsAll(listOf("jk", "女子高生", "女子校生", "女高中生")),
        )
        assertTrue(MangaSearchAliases.aliasesOf("婊子").containsAll(listOf("碧池", "びっち", "bitch")))
    }

    @Test
    fun `colour words do not expand to colour neutral stockings`() {
        assertTrue(MangaSearchAliases.aliasesOf("白丝").none { it in setOf("长筒袜", "连裤袜") })
        assertTrue(MangaSearchAliases.aliasesOf("白丝").contains("白丝袜"))
        assertTrue(MangaSearchAliases.aliasesOf("黑丝").contains("黑丝袜"))
    }

    @Test
    fun `alias table stores normalized tokens`() {
        assertEquals(setOf("寝取", "牛头人", "出轨"), MangaSearchAliases.aliasesOf("ntr").toSet())
        assertTrue(MangaSearchAliases.aliasesOf("无修正").containsAll(listOf("无码", "步兵")))
        assertTrue(MangaSearchAliases.aliasesOf("不相干的词").isEmpty())
    }
}
