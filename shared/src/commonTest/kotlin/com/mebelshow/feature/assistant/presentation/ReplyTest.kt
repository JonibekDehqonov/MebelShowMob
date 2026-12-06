package com.mebelshow.feature.assistant.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

class ReplyTest {
    @Test
    fun plainTextStaysAsItIs() {
        assertEquals(listOf(ReplyPart.Text("Здравствуйте!\nЧем помочь?")), parseReply("Здравствуйте!\nЧем помочь?"))
    }

    @Test
    fun labeledLinkKeepsItsLabel() {
        assertEquals(
            listOf(
                ReplyPart.Text("Смотрите "),
                ReplyPart.Link("https://mebelshow.com/katalog/divany", "диваны"),
                ReplyPart.Text(" в каталоге."),
            ),
            parseReply("Смотрите [диваны](https://mebelshow.com/katalog/divany) в каталоге."),
        )
    }

    /** Точка после адреса заканчивает предложение, а не ссылку. */
    @Test
    fun bareLinkLeavesTheFullStopInTheText() {
        assertEquals(
            listOf(
                ReplyPart.Text("Вот: "),
                ReplyPart.Link("https://mebelshow.com/mahsulot/oslo"),
                ReplyPart.Text(". Удачи"),
            ),
            parseReply("Вот: https://mebelshow.com/mahsulot/oslo. Удачи"),
        )
    }

    @Test
    fun boldTextIsMarked() {
        assertEquals(
            listOf(ReplyPart.Text("Цена "), ReplyPart.Text("4 800 с.", isBold = true), ReplyPart.Text(" за всё")),
            parseReply("Цена **4 800 с.** за всё"),
        )
    }
}
