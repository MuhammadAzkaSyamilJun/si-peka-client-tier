package com.sipeka.client.controller;

import com.sipeka.client.model.CabangGame;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.CurrencyFormat;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.master.CabangGameTab;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Controller MVC untuk sub-modul Cabang Game (/api/cabang-game).
 */
public final class CabangGameController extends AbstractCrudController<CabangGame, CabangGameTab> {
    private static final String ENDPOINT = "/cabang-game";

    public CabangGameController(CabangGameTab view) {
        this(view, new CrudService<>(ENDPOINT, CabangGame.class));
    }

    public CabangGameController(CabangGameTab view, CrudService<CabangGame> service) {
        super(view, service);
        setupEventHandlers();
        loadInitialData();
    }

    @Override
    protected CabangGame validateAndBuildModel() throws ValidationException {
        CabangGameTab view = getView();
        String namaGame = requireText(view.getNamaGameInput(), view.getTxtNamaGame(), "Nama Game");
        String singkatan = requireText(view.getSingkatanInput(), view.getTxtSingkatan(), "Singkatan")
                .toUpperCase(Locale.ROOT);
        int ukuran = view.getUkuranTimInput();

        BigDecimal biaya;
        try {
            biaya = CurrencyFormat.parse(view.getBiayaInput(), "Biaya Registrasi");
        } catch (ValidationException e) {
            view.getTxtBiaya().requestFocusInWindow();
            throw e;
        }

        CabangGame game = new CabangGame(0, namaGame, singkatan, ukuran, biaya);
        CabangGame selected = getSelectedItem();
        if (selected != null && selected.getActive() != null) {
            game.setActive(selected.getActive());
        }
        return game;
    }

    @Override
    protected List<CabangGame> createSampleData() {
        return SampleData.cabangGames();
    }
}
