package org.appland.settlers.rest.resource;

import org.appland.settlers.assets.CompassDirection;
import org.appland.settlers.assets.Nation;
import org.appland.settlers.maps.MapFile;
import org.appland.settlers.model.AttackStrength;
import org.appland.settlers.model.Flag;
import org.appland.settlers.model.Material;
import org.appland.settlers.model.Player;
import org.appland.settlers.model.PlayerColor;
import org.appland.settlers.model.PlayerType;
import org.appland.settlers.model.Point;
import org.appland.settlers.model.ResourceLevel;
import org.appland.settlers.model.Road;
import org.appland.settlers.model.TransportCategory;
import org.appland.settlers.model.actors.Ship;
import org.appland.settlers.model.buildings.Building;
import org.appland.settlers.model.buildings.Harbor;
import org.appland.settlers.model.buildings.Shipyard;
import org.appland.settlers.model.buildings.Storehouse;
import org.appland.settlers.model.messages.Message;
import org.json.simple.JSONArray;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.appland.settlers.rest.resource.Command.*;
import static org.appland.settlers.rest.resource.WebsocketApi.ValidationType.*;

public class Commands {
    public static final Map<Command, CommandDefinition> COMMANDS = Map.ofEntries(
            entry(BLOCK_MATERIAL, id("houseId", Storehouse.class), value("material", Material.class)),
            entry(ALLOW_MATERIAL, id("houseId", Storehouse.class), value("material", Material.class)),
            entry(SEND_OUT_MATERIAL, id("houseId", Storehouse.class), value("material", Material.class)),
            entry(STOP_SENDING_OUT_MATERIAL, id("houseId", Storehouse.class), value("material", Material.class)),
            entry(LISTEN_TO_PLAYER, id("playerId", Player.class)),
            entry(STOP_LISTENING_TO_PLAYER, id("playerId", Player.class)),
            entry(GET_TRANSPORT_PRIORITY, id("playerId", Player.class)),
            entry(LISTEN_TO_STATISTICS, id("playerId", Player.class)),
            entry(STOP_LISTENING_TO_STATISTICS, id("playerId", Player.class)),
            entry(GET_STATISTICS, id("gameId", GameResource.class), id("playerId", Player.class)),
            entry(GET_TERRAIN, id("mapId", MapFile.class)),
            entry(SET_TRANSPORT_PRIORITY, id("playerId", Player.class), value("category", TransportCategory.class), value("priority", Long.class)),
            entry(CANCEL_EVACUATION, id("houseId", Building.class)),
            entry(DISABLE_PROMOTIONS, id("houseId", Building.class)),
            entry(ENABLE_PROMOTIONS, id("houseId", Building.class)),
            entry(PAUSE_PRODUCTION, id("houseId", Building.class)),
            entry(RESUME_PRODUCTION, id("houseId", Building.class)),
            entry(DELETE_GAME, id("gameId", GameResource.class)),
            entry(FIND_NEW_ROAD, id("playerId", Player.class), value("from", Point.class), value("to", Point.class)),
            entry(EVACUATE_HOUSE, id("houseId", Building.class)),
            entry(ATTACK_HOUSE, id("playerId", Player.class), id("houseId", Building.class), value("attackers", Long.class), value("attackType", AttackStrength.class)),
            entry(SET_TOOL_PRODUCTION_PRIORITY, id("playerId", Player.class), value("tool", Material.class), value("priority", Long.class)),
            entry(GET_TOOL_PRODUCTION_PRIORITIES, id("playerId", Player.class)),
            entry(GET_CHAT_HISTORY_FOR_ROOMS, value("roomIds", JSONArray.class)),
            entry(GET_CHAT_HISTORY_FOR_ROOM, value("roomId", String.class)),
            entry(LISTEN_TO_CHAT_MESSAGES),
            entry(STOP_LISTENING_TO_CHAT_MESSAGES),
            entry(SEND_CHAT_MESSAGE_TO_ROOM, value("roomId", String.class), value("text", String.class), id("from", Player.class)),
            entry(SET_CHEATING_ON_OFF, id("gameId", GameResource.class), value("cheatingEnabled", Boolean.class)),
            entry(LISTEN_TO_GAME_LIST),
            entry(STOP_LISTENING_TO_GAME_LIST),
            entry(LISTEN_TO_GAME_INFO, id("gameId", GameResource.class)),
            entry(START_MONITORING_GAME, id("gameId", GameResource.class), id("playerId", Player.class)),
            entry(STOP_LISTENING_TO_GAME_INFO, id("gameId", GameResource.class)),
            entry(CREATE_GAME),
            entry(GET_MAP, id("mapId", MapFile.class)),
            entry(GET_MAPS),
            entry(GET_MAP_WITH_TERRAIN, id("mapId", MapFile.class)),
            entry(GET_MAPS_WITH_TERRAIN),
            entry(GET_GAMES),
            entry(UPDATE_PLAYER, id("playerId", Player.class), value("name", String.class), value("color", PlayerColor.class), value("nation", Nation.class)),
            entry(REMOVE_PLAYER, id("gameId", GameResource.class), id("playerId", Player.class)),
            entry(CREATE_PLAYER, value("name", String.class), value("color", PlayerColor.class), value("nation", Nation.class), value("type", PlayerType.class)),
            entry(ADD_PLAYER_TO_GAME, id("playerId", Player.class), id("gameId", GameResource.class)),
            entry(SET_OTHERS_CAN_JOIN, id("gameId", GameResource.class), value("othersCanJoin", Boolean.class)),
            entry(START_GAME, id("gameId", GameResource.class)),
            entry(SET_MAP, id("gameId", GameResource.class), id("mapId", MapFile.class)),
            entry(SET_INITIAL_RESOURCES, id("gameId", GameResource.class), value("resources", ResourceLevel.class)),
            entry(SET_GAME_NAME, id("gameId", GameResource.class), value("name", String.class)),
            entry(GET_GAME_INFORMATION, id("gameId", GameResource.class)),
            entry(UPGRADE, id("houseId", Building.class)),
            entry(FLAG_DEBUG_INFORMATION, id("gameId", GameResource.class), id("flagId", Flag.class)),
            entry(GET_SOLDIERS_AVAILABLE_FOR_ATTACK, id("playerId", Player.class)),
            entry(GET_POPULATE_MILITARY_FAR_FROM_BORDER, id("playerId", Player.class)),
            entry(GET_POPULATE_MILITARY_CLOSER_TO_BORDER, id("playerId", Player.class)),
            entry(GET_POPULATE_MILITARY_CLOSE_TO_BORDER, id("playerId", Player.class)),
            entry(SET_SOLDIERS_AVAILABLE_FOR_ATTACK, id("playerId", Player.class), value("amount", Long.class)),
            entry(SET_MILITARY_POPULATION_CLOSE_TO_BORDER, id("playerId", Player.class), value("population", Long.class)),
            entry(SET_MILITARY_POPULATION_CLOSER_TO_BORDER, id("playerId", Player.class), value("population", Long.class)),
            entry(SET_MILITARY_POPULATION_FAR_FROM_BORDER, id("playerId", Player.class), value("population", Long.class)),
            entry(SET_GAME_SPEED, id("gameId", GameResource.class), value("speed", GameSpeed.class)),
            entry(GET_MILITARY_SETTINGS, id("playerId", Player.class)),
            entry(GET_DEFENSE_FROM_SURROUNDING_BUILDINGS, id("playerId", Player.class)),
            entry(SET_DEFENSE_FROM_SURROUNDING_BUILDINGS, id("playerId", Player.class), value("strength", Long.class)),
            entry(GET_DEFENSE_STRENGTH, id("playerId", Player.class)),
            entry(SET_DEFENSE_STRENGTH, id("playerId", Player.class), value("strength", Long.class)),
            entry(GET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING, id("playerId", Player.class)),
            entry(SET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING, id("playerId", Player.class), value("strength", Long.class)),
            entry(PAUSE_GAME, id("gameId", GameResource.class)),
            entry(RESUME_GAME, id("gameId", GameResource.class)),
            entry(SET_IRON_BAR_QUOTAS, id("playerId", Player.class), value("armory", Long.class), value("metalworks", Long.class)),
            entry(SET_PLANK_QUOTAS, id("playerId", Player.class), value("construction", Long.class), value("shipyard", Long.class), value("metalworks", Long.class)),
            entry(GET_IRON_BAR_QUOTAS, id("playerId", Player.class)),
            entry(GET_WATER_QUOTAS, id("playerId", Player.class)),
            entry(GET_WHEAT_QUOTAS, id("playerId", Player.class)),
            entry(SET_WATER_QUOTAS, id("playerId", Player.class), value("donkeyFarm", Long.class), value("pigFarm", Long.class), value("bakery", Long.class), value("brewery", Long.class)),
            entry(SET_WHEAT_QUOTAS, id("playerId", Player.class), value("donkeyFarm", Long.class), value("pigFarm", Long.class), value("mill", Long.class), value("brewery", Long.class)),
            entry(GET_FOOD_QUOTAS, id("playerId", Player.class)),
            entry(GET_COAL_QUOTAS, id("playerId", Player.class)),
            entry(SET_FOOD_QUOTAS, id("playerId", Player.class), value("ironMine", Long.class), value("coalMine", Long.class), value("goldMine", Long.class), value("graniteMine", Long.class)),
            entry(SET_COAL_QUOTAS, id("playerId", Player.class), value("mint", Long.class), value("armory", Long.class), value("ironSmelter", Long.class)),
            entry(REMOVE_MESSAGES, id("playerId", Player.class), values("messageIds", String.class)),
            entry(REMOVE_MESSAGE, id("playerId", Player.class), id("messageId", Message.class)),
            entry(START_DETAILED_MONITORING, id("playerId", Player.class), value("id", String.class)),
            entry(STOP_DETAILED_MONITORING, id("playerId", Player.class), value("id", String.class)),
            entry(SET_RESERVED_IN_HEADQUARTERS, id("playerId", Player.class)),
            entry(INFORMATION_ON_POINTS, id("playerId", Player.class), values("points", Point.class)),
            entry(FULL_SYNC, id("gameId", GameResource.class), id("playerId", Player.class)),
            entry(CALL_SCOUT, id("playerId", Player.class), value("point", Point.class)),
            entry(CALL_GEOLOGIST, id("playerId", Player.class), value("point", Point.class)),
            entry(PLACE_BUILDING, id("playerId", Player.class), value("x", Long.class), value("y", Long.class), value("type", String.class)),
            entry(PLACE_ROAD, id("playerId", Player.class), values("road", Point.class)),
            entry(PLACE_CONNECTION, id("playerId", Player.class), values("points", Point.class)),
            entry(PLACE_FLAG, id("playerId", Player.class), value("flag", Point.class)),
            entry(PLACE_FLAG_AND_ROAD, id("playerId", Player.class), value("flag", Point.class), values("road", Point.class)),
            entry(REMOVE_ROAD, id("id", Road.class)),
            entry(REMOVE_FLAG, id("id", Flag.class)),
            entry(REMOVE_BUILDING, id("id", Building.class)),
            entry(MARK_GAME_MESSAGES_READ, id("playerId", Player.class), values("messageIds", String.class)),
            entry(CHEAT, id("playerId", Player.class), value("cheatCode", String.class)),
            entry(PREPARE_FOR_EXPEDITION, id("houseId", Harbor.class)),
            entry(START_EXPEDITION, id("shipId", Ship.class), value("direction", CompassDirection.class)),
            entry(PRODUCE_SHIPS, id("shipyardId", Shipyard.class), value("shouldProduceShips", Boolean.class))
    );

    private static Map.Entry<Command, CommandDefinition> entry(Command command, WebsocketApi.Parameter... parameters) {
        var requiredParameters = new HashSet<>(List.of(parameters));
        if (usesRequestId(command)) {
            requiredParameters.add(value("requestId", Long.class));
        }

        return Map.entry(command, new CommandDefinition(Set.copyOf(requiredParameters)));
    }

    private static boolean usesRequestId(Command command) {
        return switch (command) {
            case GET_TRANSPORT_PRIORITY, GET_STATISTICS, GET_TERRAIN, FIND_NEW_ROAD,
                    GET_TOOL_PRODUCTION_PRIORITIES, GET_CHAT_HISTORY_FOR_ROOMS, GET_CHAT_HISTORY_FOR_ROOM,
                    LISTEN_TO_GAME_INFO, START_MONITORING_GAME, CREATE_GAME, GET_MAP, GET_MAPS,
                    GET_MAP_WITH_TERRAIN, GET_MAPS_WITH_TERRAIN, GET_GAMES, UPDATE_PLAYER,
                    CREATE_PLAYER, ADD_PLAYER_TO_GAME, SET_OTHERS_CAN_JOIN, GET_GAME_INFORMATION,
                    FLAG_DEBUG_INFORMATION, GET_SOLDIERS_AVAILABLE_FOR_ATTACK,
                    GET_POPULATE_MILITARY_FAR_FROM_BORDER, GET_POPULATE_MILITARY_CLOSER_TO_BORDER,
                    GET_POPULATE_MILITARY_CLOSE_TO_BORDER, GET_MILITARY_SETTINGS,
                    GET_DEFENSE_FROM_SURROUNDING_BUILDINGS, GET_DEFENSE_STRENGTH,
                    GET_STRENGTH_WHEN_POPULATING_MILITARY_BUILDING, GET_IRON_BAR_QUOTAS,
                    GET_WATER_QUOTAS, GET_WHEAT_QUOTAS, GET_FOOD_QUOTAS, GET_COAL_QUOTAS,
                    INFORMATION_ON_POINTS, FULL_SYNC -> true;
            default -> false;
        };
    }

    private static WebsocketApi.Parameter id(String name, Class<?> type) {
        return new WebsocketApi.Parameter(name, type, BY_ID);
    }

    private static WebsocketApi.Parameter value(String name, Class<?> type) {
        return new WebsocketApi.Parameter(name, type, BY_VALUE);
    }

    private static WebsocketApi.Parameter values(String name, Class<?> type) {
        return new WebsocketApi.Parameter(name, type, BY_LIST);
    }

    public record CommandDefinition(Set<WebsocketApi.Parameter> parameters) { }
}
