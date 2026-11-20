package org.appland.settlers.fuzzing;

import org.appland.settlers.maps.utils.GeometryMapping;
import org.appland.settlers.model.Flag;
import org.appland.settlers.model.GameMap;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.ResourceLevel;
import org.appland.settlers.model.Road;
import org.appland.settlers.model.buildings.Building;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class ArgumentsHandler {

    private final InputStream inputStream;

    public ArgumentsHandler(InputStream inputStream) {
        this.inputStream = inputStream;
    }

    int getBoundedInt(int upperBoundExclusive) throws IOException {
        if (upperBoundExclusive <= 0) {
            throw new IllegalArgumentException("Upper bound must be positive");
        }

        return getUnsignedIntFor1Chars() % upperBoundExclusive;
    }

    ResourceLevel getResourceLevel() throws SettlersModelDriverException, IOException {
        var index = getIntFor2Chars();
        var values = ResourceLevel.values();
        return values[index % values.length];
    }

    int getIntFor2Chars() throws SettlersModelDriverException, IOException {
        byte[] bytes = new byte[3];

        int result = inputStream.read(bytes, 0, 2);

        if (result == -1) {
            throw new EOFException();
        }

        var remaining = new String(bytes, StandardCharsets.ISO_8859_1);

        if (remaining.length() < 2) {
            throw new SettlersModelDriverException();
        }

        return Integer.parseInt(remaining.substring(0, 2));
    }

    int getUnsignedIntFor1Chars() throws IOException {
        byte[] bytes = new byte[1];

        int result = inputStream.read(bytes, 0, 1);

        if (result == -1) {
            throw new EOFException();
        }

        return Byte.toUnsignedInt(bytes[0]);
    }

    public String getChar() throws IOException {
        byte[] bytes = new byte[1];

        int result = inputStream.read(bytes, 0, 1);

        if (result == -1) {
            throw new EOFException();
        }

        return new String(bytes, StandardCharsets.ISO_8859_1);
    }

    public Point getPointForChars() throws IOException {
        return new Point(
            getUnsignedIntFor1Chars(),
            getUnsignedIntFor1Chars()
        );
    }

    public Player getPlayerFromChar(GameMap map) throws IOException {
        int playerIndex = getUnsignedIntFor1Chars();

        var players = map.getPlayers();

        return players.get(playerIndex % players.size());
    }

    public Building getBuildingFromChar(GameMap map) throws IOException {
        int index = getUnsignedIntFor1Chars();

        return map.getBuildings().get(index % map.getBuildings().size());
    }

    public Flag getFlagFromChar(GameMap map) throws IOException {
        int index = getUnsignedIntFor1Chars();

        return map.getFlags().get(index % map.getFlags().size());
    }

    public Road getRoadFromChar(GameMap map) throws IOException {
        int index = getUnsignedIntFor1Chars();

        return map.getRoads().get(index % map.getRoads().size());
    }

    public Material getMaterialFromChar() throws IOException {
        int index = getUnsignedIntFor1Chars();

        return Material.values()[index % Material.values().length];
    }

    public Building getBuildingFromCharByPoint(GameMap map) throws IOException {
        var point = getPointByIndex(map);

        return map.getBuildingAtPoint(point);
    }

    /** Returns a valid game-map point selected from the input stream. */
    public Point getPointByIndex(GameMap map) throws IOException {
        int fileWidth = GeometryMapping.gameWidthToMapFileWidth(map.getWidth());
        int fileHeight = GeometryMapping.gameHeightToMapFileHeight(map.getHeight());
        int numberOfPoints = fileWidth * (fileHeight + 1);
        int fileIndex = getUnsignedIntFor1Chars() * getUnsignedIntFor1Chars() % numberOfPoints;
        var gamePoint = GeometryMapping.mapFileIndexToGamePoint(fileIndex, fileWidth, fileHeight);

        return new Point(gamePoint.x, gamePoint.y);
    }
}
