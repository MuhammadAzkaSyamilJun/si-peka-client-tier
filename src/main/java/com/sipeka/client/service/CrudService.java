package com.sipeka.client.service;

import com.google.gson.reflect.TypeToken;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.ApiException;
import com.sipeka.client.model.Identifiable;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Service CRUD generik untuk satu resource REST:
 * <pre>
 *   GET    {endpoint}          -> findAll()
 *   GET    {endpoint}?search=kata -> search()
 *   POST   {endpoint}          -> create()
 *   PUT    {endpoint}/{id}     -> update()
 *   DELETE {endpoint}/{id}     -> delete()
 * </pre>
 * Method blocking: panggil dari SwingWorker.
 */
public class CrudService<T extends Identifiable> {
    private final ApiClient client;
    private final String endpoint;
    private final Type listType;

    public CrudService(String endpoint, Class<T> type) {
        this(ApiClient.getInstance(), endpoint, type);
    }

    public CrudService(ApiClient client, String endpoint, Class<T> type) {
        this.client = client;
        this.endpoint = endpoint;
        this.listType = TypeToken.getParameterized(List.class, type).getType();
    }

    public List<T> findAll() throws IOException, ApiException {
        return orEmpty(client.get(endpoint, listType));
    }

    public List<T> search(String keyword) throws IOException, ApiException {
        String query = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        return orEmpty(client.get(endpoint + "?search=" + query, listType));
    }

    public void create(T item) throws IOException, ApiException {
        client.post(endpoint, item);
    }

    public void update(T item) throws IOException, ApiException {
        client.put(endpoint + "/" + item.getId(), item);
    }

    public void delete(int id) throws IOException, ApiException {
        client.delete(endpoint + "/" + id);
    }

    private List<T> orEmpty(List<T> result) {
        return result != null ? result : new ArrayList<>();
    }

    // ===== Getter =====

    public String getEndpoint() {
        return endpoint;
    }
}
