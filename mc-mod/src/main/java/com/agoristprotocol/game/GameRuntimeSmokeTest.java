package com.agoristprotocol.game;

import java.nio.file.Files;
import java.nio.file.Path;

public final class GameRuntimeSmokeTest {
    public static void main(String[] args) throws Exception {
        GameRuntime rt = GameRuntime.get();
        rt.resetNewGame();

        assert rt.credits() == 42.0 : "Expected initial 42.0 XMR-X";
        assert rt.act() == 1 : "Expected Act 1";

        boolean bought = rt.buy("medical_filters", 1);
        assert bought : "Expected buy to succeed";
        assert rt.itemCount("medical_filters") == 3 : "Expected 3 medical filters";

        boolean crafted = rt.craft("craft_field_med");
        assert crafted : "Expected crafting field medicine to succeed";
        assert rt.itemCount("field_medicine") == 1 : "Expected 1 field medicine";

        boolean biz = rt.buyBusiness("clinic");
        assert biz : "Expected clinic purchase to succeed";
        assert !rt.buyBusiness("clinic") : "Duplicate clinic purchase should fail";

        assert !rt.travel("borderlands") : "Non-adjacent jump from underbelly to borderlands should fail";
        assert rt.travel("mesh") : "Travel from underbelly to mesh should succeed";
        assert "mesh".equals(rt.district()) : "Expected current district to be mesh";

        double repBefore = rt.generalReputation();
        rt.nonAggressionViolation();
        assert rt.generalReputation() < repBefore : "NAP violation should reduce reputation";

        Path tmp = Files.createTempFile("agorist_smoke_", ".properties");
        rt.save(tmp);
        rt.resetNewGame();
        rt.load(tmp);
        assert "mesh".equals(rt.district()) : "Loaded district should be mesh";
        assert rt.businessCount() == 1 : "Loaded business count should be 1";
        Files.deleteIfExists(tmp);

        // Regression checks for fixed bugs
        rt.resetNewGame();
        assert !rt.buyBusiness("workshop") : "Workshop is a Borderlands business; must not be buyable in the Underbelly";
        rt.resetNewGame();
        rt.changeReputation("general", 0);
        assert !rt.acceptContract("global_nap") : "Contract for a locked quest must be refused";
        rt.resetNewGame();
        assert rt.acceptContract("gpu_run") : "First GPU run should succeed";
        double afterFirst = rt.credits();
        assert !rt.acceptContract("gpu_run") : "Fulfilled quest contract must not be repeatable";
        assert rt.credits() == afterFirst : "Refused contract must not change credits";

        rt.resetNewGame();
        rt.travel("mesh"); // activates signal_static
        rt.startQuest("water_price");
        rt.save(tmp = Files.createTempFile("agorist_smoke_", ".properties"));
        rt.resetNewGame();
        rt.load(tmp);
        assert rt.questJournal().stream().filter(q -> q.status() == GameRuntime.QuestStatus.ACTIVE).count() >= 2
            : "All active quests must survive a save/load round trip";
        Files.deleteIfExists(tmp);

        System.out.println("GameRuntimeSmokeTest passed: " + rt.statusLine());
    }
}
