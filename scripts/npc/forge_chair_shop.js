var pages = [{"shopId": 2220000, "category": 0, "kind": "chair", "number": 1, "label": "Chairs - page 1 (50 items)"}, {"shopId": 2220001, "category": 0, "kind": "chair", "number": 2, "label": "Chairs - page 2 (50 items)"}, {"shopId": 2220002, "category": 0, "kind": "chair", "number": 3, "label": "Chairs - page 3 (50 items)"}, {"shopId": 2220003, "category": 0, "kind": "chair", "number": 4, "label": "Chairs - page 4 (50 items)"}, {"shopId": 2220004, "category": 0, "kind": "chair", "number": 5, "label": "Chairs - page 5 (50 items)"}, {"shopId": 2220005, "category": 0, "kind": "chair", "number": 6, "label": "Chairs - page 6 (50 items)"}, {"shopId": 2220006, "category": 0, "kind": "chair", "number": 7, "label": "Chairs - page 7 (50 items)"}, {"shopId": 2220007, "category": 0, "kind": "chair", "number": 8, "label": "Chairs - page 8 (50 items)"}, {"shopId": 2220008, "category": 0, "kind": "chair", "number": 9, "label": "Chairs - page 9 (50 items)"}, {"shopId": 2220009, "category": 0, "kind": "chair", "number": 10, "label": "Chairs - page 10 (50 items)"}, {"shopId": 2220010, "category": 0, "kind": "chair", "number": 11, "label": "Chairs - page 11 (50 items)"}, {"shopId": 2220011, "category": 0, "kind": "chair", "number": 12, "label": "Chairs - page 12 (50 items)"}, {"shopId": 2220012, "category": 0, "kind": "chair", "number": 13, "label": "Chairs - page 13 (50 items)"}, {"shopId": 2220013, "category": 0, "kind": "chair", "number": 14, "label": "Chairs - page 14 (50 items)"}, {"shopId": 2220014, "category": 0, "kind": "chair", "number": 15, "label": "Chairs - page 15 (50 items)"}, {"shopId": 2220015, "category": 0, "kind": "chair", "number": 16, "label": "Chairs - page 16 (50 items)"}, {"shopId": 2220016, "category": 0, "kind": "chair", "number": 17, "label": "Chairs - page 17 (50 items)"}, {"shopId": 2220017, "category": 0, "kind": "chair", "number": 18, "label": "Chairs - page 18 (50 items)"}, {"shopId": 2220018, "category": 0, "kind": "chair", "number": 19, "label": "Chairs - page 19 (50 items)"}, {"shopId": 2220019, "category": 0, "kind": "chair", "number": 20, "label": "Chairs - page 20 (50 items)"}, {"shopId": 2220020, "category": 0, "kind": "chair", "number": 21, "label": "Chairs - page 21 (50 items)"}, {"shopId": 2220021, "category": 0, "kind": "chair", "number": 22, "label": "Chairs - page 22 (50 items)"}, {"shopId": 2220022, "category": 0, "kind": "chair", "number": 23, "label": "Chairs - page 23 (50 items)"}, {"shopId": 2220023, "category": 0, "kind": "chair", "number": 24, "label": "Chairs - page 24 (50 items)"}, {"shopId": 2220024, "category": 0, "kind": "chair", "number": 25, "label": "Chairs - page 25 (50 items)"}, {"shopId": 2220025, "category": 0, "kind": "chair", "number": 26, "label": "Chairs - page 26 (50 items)"}, {"shopId": 2220026, "category": 0, "kind": "chair", "number": 27, "label": "Chairs - page 27 (50 items)"}, {"shopId": 2220027, "category": 0, "kind": "chair", "number": 28, "label": "Chairs - page 28 (50 items)"}, {"shopId": 2220028, "category": 0, "kind": "chair", "number": 29, "label": "Chairs - page 29 (1 items)"}, {"shopId": 2220029, "category": 1, "kind": "mount", "number": 1, "label": "Mounts - page 1 (50 items)"}, {"shopId": 2220030, "category": 1, "kind": "mount", "number": 2, "label": "Mounts - page 2 (50 items)"}, {"shopId": 2220031, "category": 1, "kind": "mount", "number": 3, "label": "Mounts - page 3 (50 items)"}, {"shopId": 2220032, "category": 1, "kind": "mount", "number": 4, "label": "Mounts - page 4 (50 items)"}, {"shopId": 2220033, "category": 1, "kind": "mount", "number": 5, "label": "Mounts - page 5 (50 items)"}, {"shopId": 2220034, "category": 1, "kind": "mount", "number": 6, "label": "Mounts - page 6 (50 items)"}, {"shopId": 2220035, "category": 1, "kind": "mount", "number": 7, "label": "Mounts - page 7 (50 items)"}, {"shopId": 2220036, "category": 1, "kind": "mount", "number": 8, "label": "Mounts - page 8 (50 items)"}, {"shopId": 2220037, "category": 1, "kind": "mount", "number": 9, "label": "Mounts - page 9 (50 items)"}, {"shopId": 2220038, "category": 1, "kind": "mount", "number": 10, "label": "Mounts - page 10 (50 items)"}, {"shopId": 2220039, "category": 1, "kind": "mount", "number": 11, "label": "Mounts - page 11 (24 items)"}, {"shopId": 2220040, "category": 2, "kind": "saddle", "number": 1, "label": "Saddles - page 1 (21 items)"}];
var stage = 0, selectedPages = [], saddleOffers = [], selectedSaddle = -1;
function start() {
    cm.sendSimple("#eShanks's Chair and Mount Test Shop#n\r\nEvery item costs #b1,000 mesos#k.\r\n#L0#Chairs (1,401)#l\r\n#L1#Mounts (524)#l\r\n#L2#Saddles (21)#l");
}
function action(mode, type, selection) {
    if (mode !== 1) { stage = 4; cm.dispose(); return; }
    if (stage === 0) {
        if (selection < 0 || selection > 2 || selection !== Math.floor(selection)) { cm.dispose(); return; }
        if (selection === 2) {
            saddleOffers = cm.getForgeSaddleOffers();
            if (saddleOffers.size() === 0) { stage = 4; cm.sendOk("The saddle catalog is unavailable. Please try again later."); cm.dispose(); return; }
            var text = "#eSaddles#n\r\nEvery saddle costs 1,000 mesos. Choose one to buy.\r\n";
            for (var i = 0; i < saddleOffers.size(); i++) {
                var offer = saddleOffers.get(i);
                var name = String(offer.name()).split("#").join("").split("\r").join(" ").split("\n").join(" ");
                text += "#L" + i + "#" + name + " - " + offer.price() + " mesos#l\r\n";
            }
            stage = 3; cm.sendSimple(text); return;
        }
        selectedPages = pages.filter(function(p) { return p.category === selection; });
        var text = "Choose a page. All items cost 1,000 mesos.\r\n";
        for (var i = 0; i < selectedPages.length; i++) text += "#L" + i + "#" + selectedPages[i].label + "#l\r\n";
        stage = 1; cm.sendSimple(text);
    } else if (stage === 1) {
        if (selection < 0 || selection >= selectedPages.length || selection !== Math.floor(selection)) { cm.dispose(); return; }
        stage = 2; cm.openShopNPC(selectedPages[selection].shopId); cm.dispose();
    } else if (stage === 3) {
        if (selection < 0 || selection >= saddleOffers.size() || selection !== Math.floor(selection)) { stage = 4; cm.dispose(); return; }
        selectedSaddle = selection; stage = 5;
        var offer = saddleOffers.get(selectedSaddle);
        cm.sendYesNo("Buy " + String(offer.name()).split("#").join("") + " for " + offer.price() + " mesos?");
    } else if (stage === 5) {
        stage = 4;
        cm.sendOk(cm.buyForgeSaddle(saddleOffers.get(selectedSaddle).itemId())); cm.dispose();
    } else cm.dispose();
}
