package kekmech.ru.feature_schedule_impl

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_schedule_impl.domain.normalizeLatinHomoglyphs

class LatinHomoglyphsTest : BehaviorSpec({
    Given("Queries with Latin homoglyphs") {
        Then("Replaces uppercase homoglyphs with Cyrillic") {
            normalizeLatinHomoglyphs("ABCEHKMOPTXY") shouldBe "АВСЕНКМОРТХУ"
        }
        Then("Replaces lowercase homoglyphs with Cyrillic") {
            normalizeLatinHomoglyphs("abcehkmoptxy") shouldBe "авсенкмортху"
        }
        Then("Normalizes group numbers and room codes") {
            normalizeLatinHomoglyphs("C-12-16") shouldBe "С-12-16"
            normalizeLatinHomoglyphs("c-12m-16") shouldBe "с-12м-16"
            normalizeLatinHomoglyphs("A-300") shouldBe "А-300"
            normalizeLatinHomoglyphs("M 1/2") shouldBe "М 1/2"
        }
        Then("Normalizes mixed Cyrillic and Latin homoglyphs") {
            normalizeLatinHomoglyphs("TФ-12-17") shouldBe "ТФ-12-17"
            normalizeLatinHomoglyphs("Kоролёв") shouldBe "Королёв"
        }
    }
    Given("Queries without homoglyphs or with non-homoglyph Latin") {
        Then("Leaves pure Cyrillic untouched") {
            normalizeLatinHomoglyphs("С-12-16") shouldBe "С-12-16"
            normalizeLatinHomoglyphs("Иванов Иван") shouldBe "Иванов Иван"
        }
        Then("Leaves English words with non-homoglyph Latin letters untouched") {
            normalizeLatinHomoglyphs("hello") shouldBe "hello"
            normalizeLatinHomoglyphs("PR") shouldBe "PR"
            normalizeLatinHomoglyphs("Wi-Fi") shouldBe "Wi-Fi"
        }
        Then("Leaves empty and numeric strings untouched") {
            normalizeLatinHomoglyphs("") shouldBe ""
            normalizeLatinHomoglyphs("12-24") shouldBe "12-24"
        }
    }
})
