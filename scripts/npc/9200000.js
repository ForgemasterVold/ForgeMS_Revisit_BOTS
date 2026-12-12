var status = -1;
var nextJob = -1;

function start() {
    action(1, 0, 0);
}

function action(mode, type, selection) {
    if (mode == -1) {
        cm.dispose();
        return;
    }

    if (mode == 0) {
        cm.dispose();
        return;
    }

    status++;

    var job = cm.getJob().getId();

    // =========================
    // BEGINNER - SELECT 1ST JOB
    // =========================
    if (job == 0) {

        // 1st Job requires Level 10
        if (!checkLevel(10)) {
            return;
        }

        if (status == 0) {
            cm.sendSimple(
                "#eForgeMS Northern Paths#n\r\n\r\n" +
                "Choose your first job:\r\n\r\n" +
                "#L100##bViking#k#l\r\n" +
                "#L200##bSeer#k#l\r\n" +
                "#L300##bTracker#k#l\r\n" +
                "#L400##bShadowborn#k#l\r\n" +
                "#L500##bSeafarer#k#l"
            );
            return;
        }

        if (status == 1) {
            if ([100,200,300,400,500].indexOf(selection) < 0) { cm.dispose(); return; }
            nextJob = selection;

            cm.sendYesNo(
                "Advance to #b" + getJobName(nextJob) + "#k?"
            );
            return;
        }

        if (status == 2) {
            if ([100,200,300,400,500].indexOf(nextJob) < 0) { cm.dispose(); return; }
            cm.changeJobById(nextJob);

            cm.sendOk(
                "You are now a #b" +
                getJobName(nextJob) +
                "#k."
            );

            status = 99;
            return;
        }
    }

    // =========================
    // EXPLORER 1ST JOB
    // SELECT 2ND JOB BRANCH
    // =========================

    if (job == 100) {

        // 2nd Job requires Level 30
        if (!checkLevel(30)) {
            return;
        }

        handleBranchSelection(
            [
                [110, "Raider"],
                [120, "Shieldbearer"],
                [130, "Spearhand"]
            ],
            selection
        );
        return;
    }

    if (job == 200) {
        if (!checkLevel(30)) {
            return;
        }

        handleBranchSelection(
            [
                [210, "Ember Seer"],
                [220, "Frost Seer"],
                [230, "Runekeeper"]
            ],
            selection
        );
        return;
    }

    if (job == 300) {
        if (!checkLevel(30)) {
            return;
        }

        handleBranchSelection(
            [
                [310, "Huntsman"],
                [320, "Bolt Scout"]
            ],
            selection
        );
        return;
    }

    if (job == 400) {
        if (!checkLevel(30)) {
            return;
        }

        handleBranchSelection(
            [
                [410, "Nightstalker"],
                [420, "Outrider"]
            ],
            selection
        );
        return;
    }

    if (job == 500) {
        if (!checkLevel(30)) {
            return;
        }

        handleBranchSelection(
            [
                [510, "Wavefighter"],
                [520, "Harpooner"]
            ],
            selection
        );
        return;
    }

    // =========================
    // EXPLORER 2ND -> 3RD
    // AUTO ADVANCE
    // =========================

    switch (job) {
        case 110:
            if (!checkLevel(70)) return;
            autoAdvance(111);
            return;

        case 120:
            if (!checkLevel(70)) return;
            autoAdvance(121);
            return;

        case 130:
            if (!checkLevel(70)) return;
            autoAdvance(131);
            return;

        case 210:
            if (!checkLevel(70)) return;
            autoAdvance(211);
            return;

        case 220:
            if (!checkLevel(70)) return;
            autoAdvance(221);
            return;

        case 230:
            if (!checkLevel(70)) return;
            autoAdvance(231);
            return;

        case 310:
            if (!checkLevel(70)) return;
            autoAdvance(311);
            return;

        case 320:
            if (!checkLevel(70)) return;
            autoAdvance(321);
            return;

        case 410:
            if (!checkLevel(70)) return;
            autoAdvance(411);
            return;

        case 420:
            if (!checkLevel(70)) return;
            autoAdvance(421);
            return;

        case 510:
            if (!checkLevel(70)) return;
            autoAdvance(511);
            return;

        case 520:
            if (!checkLevel(70)) return;
            autoAdvance(521);
            return;
    }
    // =========================
    // EXPLORER 3RD -> 4TH
    // AUTO ADVANCE
    // =========================

    switch (job) {
        case 111:
            if (!checkLevel(120)) return;
            autoAdvance(112);
            return;

        case 121:
            if (!checkLevel(120)) return;
            autoAdvance(122);
            return;

        case 131:
            if (!checkLevel(120)) return;
            autoAdvance(132);
            return;

        case 211:
            if (!checkLevel(120)) return;
            autoAdvance(212);
            return;

        case 221:
            if (!checkLevel(120)) return;
            autoAdvance(222);
            return;

        case 231:
            if (!checkLevel(120)) return;
            autoAdvance(232);
            return;

        case 311:
            if (!checkLevel(120)) return;
            autoAdvance(312);
            return;

        case 321:
            if (!checkLevel(120)) return;
            autoAdvance(322);
            return;

        case 411:
            if (!checkLevel(120)) return;
            autoAdvance(412);
            return;

        case 421:
            if (!checkLevel(120)) return;
            autoAdvance(422);
            return;

        case 511:
            if (!checkLevel(120)) return;
            autoAdvance(512);
            return;

        case 521:
            if (!checkLevel(120)) return;
            autoAdvance(522);
            return;
    }
    // =========================
    // EXPLORER 4TH JOB
    // =========================

    if (
        job == 112 ||
        job == 122 ||
        job == 132 ||
        job == 212 ||
        job == 222 ||
        job == 232 ||
        job == 312 ||
        job == 322 ||
        job == 412 ||
        job == 422 ||
        job == 512 ||
        job == 522
    ) {
        cm.sendOk(
            "You have reached your final job advancement."
        );
        cm.dispose();
        return;
    }

    // =========================
    // ARAN
    // =========================

    if (job == 2000) {
        if (!checkLevel(10)) return;
        autoAdvance(2100);
        return;
    }

    if (job == 2100) {
        if (!checkLevel(30)) return;
        autoAdvance(2110);
        return;
    }

    if (job == 2110) {
        if (!checkLevel(70)) return;
        autoAdvance(2111);
        return;
    }

    if (job == 2111) {
        if (!checkLevel(120)) return;
        autoAdvance(2112);
        return;
    }
    // Aran final
    if (job == 2112) {
        cm.sendOk(
            "You have reached your final Aran advancement."
        );
        cm.dispose();
        return;
    }

    // Cygnus paths: 10 / 30 / 70 / 120, matching existing v83 job IDs.
    if (job == 1000) {
        if (!checkLevel(10)) return;
        handleBranchSelection([[1100,"Dawn Warrior"],[1200,"Blaze Wizard"],
            [1300,"Wind Archer"],[1400,"Night Walker"],[1500,"Thunder Breaker"]], selection);
        return;
    }
    var cygnusRoots = [1100,1200,1300,1400,1500];
    for (var c = 0; c < cygnusRoots.length; c++) {
        var root = cygnusRoots[c];
        if (job == root) { if (checkLevel(30)) autoAdvance(root+10); return; }
        if (job == root+10) { if (checkLevel(70)) autoAdvance(root+11); return; }
        if (job == root+11) { if (checkLevel(120)) autoAdvance(root+12); return; }
        if (job == root+12) { cm.sendOk("Your final Cygnus advancement is complete. Your final skill book contains the original GMS capstones. Your level cap and rebirth requirement are 200."); cm.dispose(); return; }
    }

    // =========================
    // UNSUPPORTED JOB
    // =========================

    cm.sendOk(
        "DEBUG\r\n\r\n" +
        "Current Job ID: #b" + job + "#k\r\n" +
        "Current Job Name: #b" + getJobName(job) + "#k"
    );
    cm.dispose();
}


// ======================================
// BRANCH SELECTION HELPER
// ======================================

function handleBranchSelection(options, selection) {
    if (status == 0) {
        var text =
            "#eForgeMS Northern Paths#n\r\n\r\n" +
            "Choose your second job:\r\n\r\n";

        for (var i = 0; i < options.length; i++) {
            text +=
                "#L" +
                options[i][0] +
                "##b" +
                options[i][1] +
                "#k#l\r\n";
        }

        cm.sendSimple(text);
        return;
    }

    if (status == 1) {
        if (!options.some(function(option) { return option[0] == selection; })) { cm.dispose(); return; }
        nextJob = selection;

        cm.sendYesNo(
            "Advance to #b" +
            getJobName(nextJob) +
            "#k?"
        );
        return;
    }

    if (status == 2) {
        if (!options.some(function(option) { return option[0] == nextJob; })) { cm.dispose(); return; }
        cm.changeJobById(nextJob);

        cm.sendOk(
            "You are now a #b" +
            getJobName(nextJob) +
            "#k."
        );

        status = 99;
        return;
    }
}


// ======================================
// AUTO ADVANCEMENT HELPER
// ======================================

function autoAdvance(jobId) {
    if (status == 0) {
        nextJob = jobId;

        cm.sendYesNo(
            "Your next advancement is #b" +
            getJobName(nextJob) +
            "#k.\r\n\r\n" +
            "Would you like to advance?"
        );

        return;
    }

    if (status == 1) {
        if (nextJob != jobId) { cm.dispose(); return; }
        cm.changeJobById(nextJob);

        cm.sendOk(
            "Advancement complete.\r\n\r\n" +
            "You are now a #b" +
            getJobName(nextJob) +
            "#k."
        );

        status = 99;
        return;
    }
}

// ======================================
// LEVEL REQUIREMENT HELPER
// ======================================

function checkLevel(requiredLevel) {
    var currentLevel = cm.getLevel();

    if (currentLevel < requiredLevel) {
        cm.sendOk(
            "You are not ready for your next job advancement yet.\r\n\r\n" +
            "Required Level: #r" + requiredLevel + "#k\r\n" +
            "Your Level: #b" + currentLevel + "#k"
        );

        cm.dispose();
        return false;
    }

    return true;
}
// ======================================
// JOB NAME HELPER
// ======================================

function getJobName(job) {
    var cygnus = {1100:"Dawn Warrior",1200:"Blaze Wizard",1300:"Wind Archer",1400:"Night Walker",1500:"Thunder Breaker"};
    for (var root in cygnus) {
        var id = parseInt(root,10);
        if (job == id || job == id+10 || job == id+11 || job == id+12) return cygnus[root];
    }
    return cm.getJobName(job);
}
