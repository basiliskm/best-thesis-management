package gr.aueb.cf.galaxis.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CodeListValueTest {
    @Test
    void aRenameTrimsTheNameAndKeepsTheCode() {
        CodeListValue city = new CodeListValue(CodeLists.CITY, "CITY_VOLOS", "Volos", 70);

        city.rename("  Volos city ");

        assertThat(city.getUcode()).isEqualTo("CITY_VOLOS");
        assertThat(city.getDescription()).isEqualTo("Volos city");
    }

    @Test
    void aValueIsDeactivatedAndActivatedAgainAndMoves() {
        CodeListValue city = new CodeListValue(CodeLists.CITY, "CITY_VOLOS", "Volos", 70);
        assertThat(city.isActive()).isTrue();

        city.retire();
        assertThat(city.isActive()).isFalse();
        city.activate();
        assertThat(city.isActive()).isTrue();

        city.moveTo(10);
        assertThat(city.getDisplayOrder()).isEqualTo(10);
    }

    @Test
    void onlyTheListsWithoutAnEnumHaveTheirOwnPrefix() {
        assertThat(CodeLists.isBoundToEnum(CodeLists.APP_ROLES)).isTrue();
        assertThat(CodeLists.isBoundToEnum(CodeLists.CITY)).isFalse();
        assertThat(CodeLists.isBoundToEnum(CodeLists.JOB_CATEGORY)).isFalse();
        assertThat(CodeLists.valuePrefix(CodeLists.JOB_CATEGORY)).isEqualTo("CAT_");
        assertThat(CodeLists.valuePrefix(CodeLists.CITY)).isEqualTo("CITY_");
        assertThat(CodeLists.valuePrefix("SKILL")).isEqualTo("SKILL_");
    }

    @Test
    void theNameFollowsTheLanguageAndFallsBackToEnglish() {
        CodeListValue value = new CodeListValue("CITY", "CITY_VOLOS", "Volos", 70);
        assertThat(value.nameIn("el")).isEqualTo("Volos");

        value.renameInGreek("  Βόλος ");
        assertThat(value.nameIn("el")).isEqualTo("Βόλος");
        assertThat(value.nameIn("en")).isEqualTo("Volos");

        value.renameInGreek(" ");
        assertThat(value.getDescriptionEl()).isNull();
    }
}
