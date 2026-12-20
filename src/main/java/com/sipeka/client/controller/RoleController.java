package com.sipeka.client.controller;

import com.sipeka.client.model.Role;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.user.RoleTab;

import java.util.List;

/**
 * Controller MVC untuk sub-modul Role & Hak Akses (/api/role).
 */
public final class RoleController extends AbstractCrudController<Role, RoleTab> {
    private static final String ENDPOINT = "/role";

    public RoleController(RoleTab view) {
        this(view, new CrudService<>(ENDPOINT, Role.class));
    }

    public RoleController(RoleTab view, CrudService<Role> service) {
        super(view, service);
        setupEventHandlers();
        loadInitialData();
    }

    @Override
    protected Role validateAndBuildModel() throws ValidationException {
        RoleTab view = getView();
        String namaRole = requireText(view.getNamaRoleInput(), view.getTxtNamaRole(), "Nama Role");
        String deskripsi = view.getDeskripsiInput() != null ? view.getDeskripsiInput().trim() : "";
        return new Role(0, namaRole, view.isAksesKasSelected(), deskripsi);
    }

    @Override
    protected List<Role> createSampleData() {
        return SampleData.roles();
    }
}
