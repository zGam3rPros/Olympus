package com.olympusprison.prisoncore.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerProfileTest {
    @Test
    void doesNotAllowImplicitSeasonReplacement() {
        UUID uuid = UUID.randomUUID();
        AccountData account = new AccountData(
            uuid, "Olympian", VipTier.NONE, null, Set.of(), PlayerSettings.defaults()
        );
        PlayerProfile profile = new PlayerProfile(account, SeasonData.initial(1));

        assertThrows(IllegalArgumentException.class,
            () -> profile.replaceSeasonData(SeasonData.initial(2), ProfileSection.PROGRESSION));
    }

    @Test
    void tracksOnlyExplicitlyChangedSections() {
        UUID uuid = UUID.randomUUID();
        AccountData account = new AccountData(
            uuid, "Olympian", VipTier.NONE, null, Set.of(), PlayerSettings.defaults()
        );
        PlayerProfile profile = new PlayerProfile(account, SeasonData.initial(1));

        profile.replaceAccountData(
            new AccountData(uuid, "Olympian", VipTier.POSEIDON, Instant.now().plusSeconds(60),
                Set.of(), PlayerSettings.defaults()),
            ProfileSection.ACCOUNT
        );

        assertEquals(Set.of(ProfileSection.ACCOUNT), profile.dirtySectionsSnapshot());
    }
}
