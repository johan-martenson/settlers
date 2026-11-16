package org.appland.settlers.rest.resource;

import java.util.HashMap;
import java.util.List;

public class IdManager {

    private final HashMap<Object, Integer> objectToId;
    private int ids;
    private final HashMap<Integer, Object> idToObject;
    final static IdManager idManager = new IdManager();

    public IdManager() {
        objectToId = new HashMap<>();
        idToObject = new HashMap<>();
        ids = 0;
    }

    public String getId(Object o) {
        synchronized (objectToId) {
            if (!objectToId.containsKey(o)) {
                ids++;

                objectToId.put(o, ids);
                idToObject.put(ids, o);
            }
        }

        return Integer.toString(objectToId.get(o));
    }

    public Object getObject(String id) {
        int numberId;

        try {
            numberId = Integer.parseInt(id);
        } catch (NumberFormatException exception) {
            return null;
        }

        synchronized (objectToId) {
            return idToObject.get(numberId);
        }
    }

    Object getObject(int id) {
        synchronized (objectToId) {
            return idToObject.get(id);
        }
    }

    public List<String> getIds(Class<?> type) {
        synchronized (objectToId) {
            return idToObject.entrySet().stream()
                    .filter(entry -> type.isInstance(entry.getValue()))
                    .map(entry -> entry.getKey().toString())
                    .sorted((first, second) -> Integer.compare(Integer.parseInt(first), Integer.parseInt(second)))
                    .toList();
        }
    }

    void remove(Object gameObject) {
        synchronized (objectToId) {
            var id = objectToId.remove(gameObject);

            if (id != null) {
                idToObject.remove(id);
            }
        }
    }

    public void updateObject(Object oldObject, Object updatedObject) {
        synchronized (objectToId) {
            Integer id = objectToId.get(oldObject);

            if (id == null) {
                return;
            }

            objectToId.remove(oldObject);
            idToObject.remove(id);

            idToObject.put(id, updatedObject);
            objectToId.put(updatedObject, id);
        }
    }

    void clear() {
        synchronized (objectToId) {
            objectToId.clear();
            idToObject.clear();
            ids = 0;
        }
    }
}
