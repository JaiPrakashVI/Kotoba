package com.kotoba.jlpt.data.importer

import com.kotoba.jlpt.core.model.ContextSentence
import com.kotoba.jlpt.core.model.KanaItem
import com.kotoba.jlpt.core.model.QuoteItem
import com.kotoba.jlpt.core.model.SimilarKanjiPair

object CuratedContent {
    val quotes: List<QuoteItem> = listOf(
        QuoteItem("q1", "一歩ずつ、前へ。", "いっぽずつ、まえへ。", "One step at a time, forward.", "Encouraging daily reminder for steady study."),
        QuoteItem("q2", "継続は力なり。", "けいぞくはちからなり。", "Continuity is strength.", "Traditional Japanese proverb."),
        QuoteItem("q3", "千里の道も一歩から。", "せんりのみちもいっぽから。", "Even a thousand-mile journey begins with a single step.", "Classic proverb emphasizing small beginnings."),
        QuoteItem("q4", "石の上にも三年。", "いしのうえにもさんねん。", "Perseverance eventually pays off.", "Literally: three years on a cold stone."),
        QuoteItem("q5", "七転び八起き。", "ななころびやおき。", "Fall seven times, get up eight.", "Proverb about resilience."),
        QuoteItem("q6", "習うより慣れよ。", "ならうよりなれよ。", "Practice is better than theory.", "Literally: get used to it rather than only studying."),
        QuoteItem("q7", "一期一会。", "いちごいちえ。", "One time, one meeting — treasure every encounter.", "Tea ceremony idiom."),
        QuoteItem("q8", "急がば回れ。", "いそがばまわれ。", "If in a hurry, take the longer safe path.", "More haste, less speed."),
        QuoteItem("q9", "知るは一時の恥、知らぬは一生の恥。", "しるはいっときのはじ、しらぬはいっしょうのはじ。", "Asking brings a moment's shyness; not asking leaves lifelong ignorance.", "Proverb celebrating curiosity."),
        QuoteItem("q10", "今日できることを明日に延ばすな。", "きょうできることをあしたにのばすな。", "Do not put off until tomorrow what you can do today.", "Simple study reflection."),
        QuoteItem("q11", "小さな積み重ねが、大きな変化になる。", "ちいさなつみかさねが、おおきなへんかになる。", "Small daily layers build great change.", "Reviewed original study sentence."),
        QuoteItem("q12", "見る前に跳ぶな、でも見て止まるな。", "みるまえにとぶな、でもみてとまるな。", "Look before you leap, yet keep moving forward.", "Reviewed original reflection."),
    )

    val similarKanjiPairs: List<SimilarKanjiPair> = listOf(
        SimilarKanjiPair("s1", "日", "目", "N5", "日 (sun/day) has 1 inner horizontal line; 目 (eye) has 2."),
        SimilarKanjiPair("s2", "土", "士", "N5", "土 (earth) has a wider bottom stroke; 士 (samurai/scholar) has a wider top stroke."),
        SimilarKanjiPair("s3", "人", "入", "N5", "人 (person) leans right on top; 入 (enter) leans left on top."),
        SimilarKanjiPair("s4", "未", "末", "N3", "未 (not yet) has a shorter top bar; 末 (end) has a wider top bar."),
        SimilarKanjiPair("s5", "大", "犬", "N5", "犬 (dog) adds a small dot on the upper right of 大 (big)."),
        SimilarKanjiPair("s6", "牛", "午", "N4", "牛 (cow) pokes its vertical stroke through the top bar; 午 (noon) stops below it."),
        SimilarKanjiPair("s7", "白", "自", "N5", "白 (white) has 1 middle line; 自 (self) has 2."),
        SimilarKanjiPair("s8", "千", "干", "N5", "千 (thousand) curves left at the top; 干 (dry) has a flat top stroke."),
        SimilarKanjiPair("s9", "待", "持", "N4", "待 (wait) uses 彳 (step/go); 持 (hold) uses 扌 (hand)."),
        SimilarKanjiPair("s10", "休", "体", "N5", "休 (rest) is person + tree (木); 体 (body) is person + root/origin (本)."),
        SimilarKanjiPair("s11", "右", "左", "N5", "右 (right) has 口 (mouth); 左 (left) has 工 (craft)."),
        SimilarKanjiPair("s12", "問", "聞", "N4", "問 (ask) has 口 inside the gate; 聞 (hear) has 耳 (ear)."),
        SimilarKanjiPair("s13", "海", "毎", "N4", "海 (sea) adds water radical 氵 to 毎 (every)."),
        SimilarKanjiPair("s14", "飲", "飯", "N4", "飲 (drink) ends with 欠 (yawn/open mouth); 飯 (meal) ends with 反."),
        SimilarKanjiPair("s15", "晴", "清", "N3", "晴 (clear weather) uses 日 (sun); 清 (pure) uses 氵 (water)."),
        SimilarKanjiPair("s16", "場", "揚", "N4", "場 (place) uses 土 (earth); 揚 (raise/fry) uses 扌 (hand)."),
    )

    val contextSentences: List<ContextSentence> = listOf(
        ContextSentence("c1", "毎日、日本語を少しずつ勉強します。", "まいにち、にほんごをすこしずつべんきょうします。", "I study Japanese little by little every day.", "毎", "まい", "every", "N5"),
        ContextSentence("c2", "駅の近くで友達と会いました。", "えきのちかくでともだちとあいました。", "I met a friend near the station.", "駅", "えき", "station", "N4"),
        ContextSentence("c3", "朝、公園を歩くのが好きです。", "あさ、こうえんをあるくのがすきです。", "I like walking in the park in the morning.", "朝", "あさ", "morning", "N4"),
        ContextSentence("c4", "新しい本を買って、家に帰りました。", "あたらしいほんをかって、いえにかえりました。", "I bought a new book and returned home.", "新", "あたら", "new", "N5"),
        ContextSentence("c5", "山の上からきれいな空が見えます。", "やまのうえからきれいなそらがみえます。", "From the top of the mountain, you can see a clear sky.", "山", "やま", "mountain", "N5"),
        ContextSentence("c6", "明日は雨が降るかもしれません。", "あしたはあめがふるかもしれません。", "It might rain tomorrow.", "雨", "あめ", "rain", "N5"),
        ContextSentence("c7", "時間に余裕を持って出発しましょう。", "じかんによゆうをもってしゅっぱつしましょう。", "Let's leave with plenty of time to spare.", "時", "じ", "time", "N5"),
        ContextSentence("c8", "電車が五分遅れています。", "でんしゃがごふんおくれています。", "The train is five minutes late.", "電", "でん", "electricity", "N5"),
        ContextSentence("c9", "図書館で静かに本を読みました。", "としょかんでしずかにほんをよみました。", "I quietly read a book at the library.", "静", "しず", "quiet", "N3"),
        ContextSentence("c10", "約束の時間を守ることは大切です。", "やくそくのじかんをまもることはたいせつです。", "Keeping an agreed time is important.", "約", "やく", "promise", "N3"),
        ContextSentence("c11", "昨日の映画はとても面白かったです。", "きのうのえいがはとてもおもしろかったです。", "Yesterday's movie was very interesting.", "映", "えい", "reflect / film", "N4"),
        ContextSentence("c12", "季節が変わると空気も変わります。", "きせつがかわるとくうきもかわります。", "When the season changes, the air changes too.", "変", "か", "change", "N3"),
    )

    val hiragana: List<KanaItem> = listOf(
        "あ" to "a", "い" to "i", "う" to "u", "え" to "e", "お" to "o",
        "か" to "ka", "き" to "ki", "く" to "ku", "け" to "ke", "こ" to "ko",
        "さ" to "sa", "し" to "shi", "す" to "su", "せ" to "se", "そ" to "so",
        "た" to "ta", "ち" to "chi", "つ" to "tsu", "て" to "te", "と" to "to",
        "な" to "na", "に" to "ni", "ぬ" to "nu", "ね" to "ne", "の" to "no",
        "は" to "ha", "ひ" to "hi", "ふ" to "fu", "へ" to "he", "ほ" to "ho",
        "ま" to "ma", "み" to "mi", "む" to "mu", "め" to "me", "も" to "mo",
        "や" to "ya", "ゆ" to "yu", "よ" to "yo",
        "ら" to "ra", "り" to "ri", "る" to "ru", "れ" to "re", "ろ" to "ro",
        "わ" to "wa", "を" to "wo", "ん" to "n",
    ).mapIndexed { idx, (ch, rom) ->
        KanaItem("h_${ch[0].code}", ch, rom, "HIRAGANA", rowLabelFor(idx), idx)
    }

    val katakana: List<KanaItem> = listOf(
        "ア" to "a", "イ" to "i", "ウ" to "u", "エ" to "e", "オ" to "o",
        "カ" to "ka", "キ" to "ki", "ク" to "ku", "ケ" to "ke", "コ" to "ko",
        "サ" to "sa", "シ" to "shi", "ス" to "su", "セ" to "se", "ソ" to "so",
        "タ" to "ta", "チ" to "chi", "ツ" to "tsu", "テ" to "te", "ト" to "to",
        "ナ" to "na", "ニ" to "ni", "ヌ" to "nu", "ネ" to "ne", "ノ" to "no",
        "ハ" to "ha", "ヒ" to "hi", "フ" to "fu", "ヘ" to "he", "ホ" to "ho",
        "マ" to "ma", "ミ" to "mi", "ム" to "mu", "メ" to "me", "モ" to "mo",
        "ヤ" to "ya", "ユ" to "yu", "ヨ" to "yo",
        "ラ" to "ra", "リ" to "ri", "ル" to "ru", "レ" to "re", "ロ" to "ro",
        "ワ" to "wa", "ヲ" to "wo", "ン" to "n",
    ).mapIndexed { idx, (ch, rom) ->
        KanaItem("k_${ch[0].code}", ch, rom, "KATAKANA", rowLabelFor(idx), idx)
    }

    private fun rowLabelFor(idx: Int): String = when {
        idx < 5 -> "A-row"
        idx < 10 -> "K-row"
        idx < 15 -> "S-row"
        idx < 20 -> "T-row"
        idx < 25 -> "N-row"
        idx < 30 -> "H-row"
        idx < 35 -> "M-row"
        idx < 38 -> "Y-row"
        idx < 43 -> "R-row"
        else -> "W/N"
    }

    fun quoteForDay(dayKey: String): QuoteItem {
        val hash = dayKey.hashCode().let { if (it < 0) -it else it }
        return quotes[hash % quotes.size]
    }

    fun examplesForKanji(ch: String): List<ContextSentence> =
        contextSentences.filter { it.targetKanji == ch || it.sentence.contains(ch) }
}
