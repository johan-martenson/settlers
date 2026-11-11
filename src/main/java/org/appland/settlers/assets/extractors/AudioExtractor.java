package org.appland.settlers.assets.extractors;

import org.appland.settlers.assets.GameResourceType;
import org.appland.settlers.assets.InvalidFormatException;
import org.appland.settlers.assets.UnknownResourceTypeException;
import org.appland.settlers.assets.WaveGameResource;
import org.appland.settlers.assets.decoders.LstDecoder;
import org.appland.settlers.assets.gamefiles.SoundLst;
import org.appland.settlers.assets.resources.Palette;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class AudioExtractor {
    private record TitleAndFilename(String title, String filename) { }

    public static boolean debug = false;

    private static void debugPrint(String text) {
        if (debug) {
            System.out.println(text);
        }
    }

    private static final List<TitleAndFilename> MUSIC_TITLE_AND_FILENAMES = new ArrayList<>(List.of(
            new TitleAndFilename("Track 1", "audio/01_-_Track_01.mp3"),
            new TitleAndFilename("Track 2", "audio/02_-_Track_02.mp3"),
            new TitleAndFilename("Track 3", "audio/03_-_Track_03.mp3"),
            new TitleAndFilename("Track 4", "audio/04_-_Track_04.mp3"),
            new TitleAndFilename("Track 5", "audio/05_-_Track_05.mp3"),
            new TitleAndFilename("Track 6", "audio/06_-_Track_06.mp3"),
            new TitleAndFilename("Track 7", "audio/07_-_Track_07.mp3"),
            new TitleAndFilename("Track 8", "audio/08_-_Track_08.mp3")
    ));

    public static void extractAudioAssets(String fromDir, String toDir, Palette defaultPalette) throws IOException, UnknownResourceTypeException, InvalidFormatException {

        // Write the music atlas
        var jsonSongs = new JSONArray();

        for (var titleAndFilename : MUSIC_TITLE_AND_FILENAMES) {
            var jsonSong = new JSONObject();

            jsonSong.put("path", toDir + "/" + titleAndFilename.filename);
            jsonSong.put("title", titleAndFilename.title);

            jsonSongs.add(jsonSong);
        }

        // Write the audio atlas for the music
        Files.writeString(Paths.get(toDir, "audio-atlas-music.json"), jsonSongs.toJSONString());

        Files.createDirectory(Paths.get(toDir, "audio"));

        // The music files are converted from XMI to MP3s outside this tool. Tell the user where to place them:
        debugPrint("ACTION: place the music files in audio/song[0-9].mp3");

        // Extract each individual sound
        var gameResources = LstDecoder.loadLstFile(fromDir + "/" + SoundLst.FILENAME, defaultPalette);

        debugPrint(gameResources.toString());

        // Save each wave file, so we can try to figure out when they are used
        for (int i = 0; i < gameResources.size(); i++) {
            var gameResource = gameResources.get(i);

            if (gameResource.getType() == GameResourceType.WAVE_SOUND) {
                var waveGameResource = (WaveGameResource) gameResource;
                var waveFile1 = waveGameResource.getWaveFile();

                waveFile1.writeToFile(toDir + "/wavefile-" + i + ".wave");
            }
        }

        // Write sounds
        var sounds = new HashMap<String, Integer>();

        sounds.put(toDir + "/audio/fire.wave", SoundLst.FIRE);
        sounds.put(toDir + "/audio/fighting-hit-0.wave", SoundLst.FIGHTING_HIT_0);
        sounds.put(toDir + "/audio/fighting-unknown.wave", SoundLst.FIGHTING_UNKNOWN);
        sounds.put(toDir + "/audio/fighting-soldier-died.wave", SoundLst.FIGHTING_SOLDIER_DIED);
        sounds.put(toDir + "/audio/fighting-hit-1.wave", SoundLst.FIGHTING_HIT_1);
        sounds.put(toDir + "/audio/woodcutter-0.wave", SoundLst.CARPENTER_0);
        sounds.put(toDir + "/audio/woodcutter-1.wave", SoundLst.CARPENTER_1);
        sounds.put(toDir + "/audio/pig-breeder-0.wave", SoundLst.PIG_BREEDER_WORKING);
        sounds.put(toDir + "/audio/pig-breeder-1.wave", SoundLst.PIG_OINK);
        sounds.put(toDir + "/audio/shipwright-0.wave", SoundLst.SHIPWRIGHT_0);
        sounds.put(toDir + "/audio/shipwright-1.wave", SoundLst.SHIPWRIGHT_1);
        sounds.put(toDir + "/audio/forester-0.wave", SoundLst.FORESTER_PLANTING_TREE);
        sounds.put(toDir + "/audio/forester-1.wave", SoundLst.FORESTER_SHOVELING);
        sounds.put(toDir + "/audio/iron-founder-and-brewer.wave", SoundLst.MINTER_MINTING);
        sounds.put(toDir + "/audio/farmer.wave", SoundLst.FARMER);
        sounds.put(toDir + "/audio/miner.wave", SoundLst.MINER_MINING);
        sounds.put(toDir + "/audio/geologist-digging-0.wave", SoundLst.GEOLOGIST_DIGGING_0);
        sounds.put(toDir + "/audio/geologist-digging-1.wave", SoundLst.GEOLOGIST_DIGGING_1);

        // TODO: brewer is at 51 which maps where?

        sounds.put(toDir + "/audio/builder-kneeling-hammering.wave", SoundLst.BUILDER_KNEELING_HAMMERING);
        sounds.put(toDir + "/audio/builder-standing-hammering.wave", SoundLst.BUILDER_STANDING_HAMMERING);
        sounds.put(toDir + "/audio/stonemason-hacking.wave", SoundLst.STONEMASON_HACKING);
        sounds.put(toDir + "/audio/miller.wave", SoundLst.MILLER);
        sounds.put(toDir + "/audio/butcher.wave", SoundLst.BUTCHER_BUTCHERING);
        sounds.put(toDir + "/audio/fisherman.wave", SoundLst.FISHERMAN_CAST_OR_RETRIEVE);
        sounds.put(toDir + "/audio/planer-0.wave", SoundLst.PLANER_0);
        sounds.put(toDir + "/audio/planer-1.wave", SoundLst.PLANER_SHOVELING);
        sounds.put(toDir + "/audio/woodcutter-cutting.wave", SoundLst.WOODCUTTER_CUTTING);
        sounds.put(toDir + "/audio/falling-tree.wave", SoundLst.FALLING_TREE);
        sounds.put(toDir + "/audio/baker-baking.wave", SoundLst.BAKER_BAKING);
        sounds.put(toDir + "/audio/hunter.wave", SoundLst.HUNTER_SHOOTING);
        sounds.put(toDir + "/audio/metalworker-0.wave", SoundLst.METALWORKER_0);
        sounds.put(toDir + "/audio/metalworker-1.wave", SoundLst.METALWORKER_1);
        sounds.put(toDir + "/audio/metalworker-2.wave", SoundLst.METALWORKER_2);
        sounds.put(toDir + "/audio/armorer.wave", SoundLst.ARMORER);
        sounds.put(toDir + "/audio/courier-with-boat.wave", SoundLst.COURIER_WALKING_OR_CARRYING);
        sounds.put(toDir + "/audio/well-worker.wave", SoundLst.WELL_WORKER_DRAWING_WATER);

        sounds.put(toDir + "/audio/duck-quack.wave", SoundLst.DUCK_QUACK);
        sounds.put(toDir + "/audio/geologist-finding.wave", SoundLst.GEOLOGIST_FOUND_ORE);
        sounds.put(toDir + "/audio/new-message.wave", SoundLst.MILITARY_BUILDING_OCCUPIED);
        sounds.put(toDir + "/audio/new-message.wave", SoundLst.NEW_MESSAGE);

        sounds.put(toDir + "/audio/tree-rustling-1.wave", SoundLst.TREE_RUSTLING_1);
        sounds.put(toDir + "/audio/tree-rustling-2.wave", SoundLst.TREE_RUSTLING_2);
        sounds.put(toDir + "/audio/tree-rustling-3.wave", SoundLst.TREE_RUSTLING_3);

        sounds.put(toDir + "/audio/bird-chirping-1.wave", SoundLst.BIRD_0);
        sounds.put(toDir + "/audio/bird-chirping-2.wave", SoundLst.BIRD_1);
        sounds.put(toDir + "/audio/bird-chirping-3.wave", SoundLst.BIRD_2);
        sounds.put(toDir + "/audio/bird-chirping-4.wave", SoundLst.BIRD_3);
        sounds.put(toDir + "/audio/bird-chirping-5.wave", SoundLst.BIRD_4);

        // TODO: add additional sounds
        // TODO: verify that the offset remains correct. Brewer has sound 51?
        sounds.forEach((path, value) -> ((WaveGameResource) gameResources.get(value)).getWaveFile().writeToFile(path));
    }
}
