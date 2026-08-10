package com.olympusprison.prisoncore.player;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

public final class PlayerProfile {
    private final UUID uuid;
    private AccountData accountData;
    private SeasonData seasonData;
    private final EnumSet<ProfileSection> dirtySections = EnumSet.noneOf(ProfileSection.class);

    public PlayerProfile(AccountData accountData, SeasonData seasonData) {
        this.uuid = accountData.uuid();
        this.accountData = accountData;
        this.seasonData = seasonData;
    }

    public UUID uuid() {
        return uuid;
    }

    public synchronized AccountData accountData() {
        return accountData;
    }

    public synchronized SeasonData seasonData() {
        return seasonData;
    }

    public synchronized void replaceAccountData(AccountData value, ProfileSection... changed) {
        if (!uuid.equals(value.uuid())) {
            throw new IllegalArgumentException("Cannot replace profile UUID");
        }
        accountData = value;
        Collections.addAll(dirtySections, changed);
    }

    public synchronized void replaceSeasonData(SeasonData value, ProfileSection... changed) {
        if (value.seasonId() != seasonData.seasonId()) {
            throw new IllegalArgumentException("Cannot replace active Season implicitly");
        }
        seasonData = value;
        Collections.addAll(dirtySections, changed);
    }

    public synchronized Set<ProfileSection> dirtySectionsSnapshot() {
        return Set.copyOf(dirtySections);
    }

    public synchronized void markClean(Set<ProfileSection> persisted) {
        dirtySections.removeAll(persisted);
    }
}
