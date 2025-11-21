package com.cgvsu.objreader;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;

public class ObjReader {

    private static final String OBJ_VERTEX_TOKEN = "v";
    private static final String OBJ_TEXTURE_TOKEN = "vt";
    private static final String OBJ_NORMAL_TOKEN = "vn";
    private static final String OBJ_FACE_TOKEN = "f";

    public static Model read(String fileContent) {
        Model result = new Model();

        int lineInd = 0;
        Scanner scanner = new Scanner(removeBOM(fileContent));

        while (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            lineInd++;

            if (line.isEmpty() || line.startsWith("#")) continue;

            ArrayList<String> words = new ArrayList<>(Arrays.asList(line.split("\\s+")));
            if (words.isEmpty()) continue;

            String token = words.removeFirst();

            switch (token) {
                case OBJ_VERTEX_TOKEN ->
                        result.getVertices().add(parseVertex(words, lineInd));
                case OBJ_TEXTURE_TOKEN ->
                        result.getTextureVertices().add(parseTextureVertex(words, lineInd));
                case OBJ_NORMAL_TOKEN ->
                        result.getNormals().add(parseNormal(words, lineInd));
                case OBJ_FACE_TOKEN ->
                        result.getPolygons().add(parseFace(words, lineInd, result));
                default -> {}
            }
        }

        validateModel(result);

        return result;
    }

    protected static Vector3f parseVertex(ArrayList<String> words, int lineInd) {
        if (words.size() != 3)
            throw new ObjReaderException("Vertex must contain exactly 3 numbers.", lineInd);

        try {
            return new Vector3f(
                    Float.parseFloat(words.get(0)),
                    Float.parseFloat(words.get(1)),
                    Float.parseFloat(words.get(2))
            );
        } catch (NumberFormatException e) {
            throw new ObjReaderException("Failed to parse float value.", lineInd);
        }
    }

    protected static Vector2f parseTextureVertex(ArrayList<String> words, int lineInd) {
        if (words.size() != 2)
            throw new ObjReaderException("Texture vertex must contain exactly 2 numbers.", lineInd);

        try {
            return new Vector2f(
                    Float.parseFloat(words.get(0)),
                    Float.parseFloat(words.get(1))
            );
        } catch (NumberFormatException e) {
            throw new ObjReaderException("Failed to parse float value.", lineInd);
        }
    }

    protected static Vector3f parseNormal(ArrayList<String> words, int lineInd) {
        if (words.size() != 3)
            throw new ObjReaderException("Normal must contain exactly 3 numbers.", lineInd);

        try {
            return new Vector3f(
                    Float.parseFloat(words.get(0)),
                    Float.parseFloat(words.get(1)),
                    Float.parseFloat(words.get(2))
            );
        } catch (NumberFormatException e) {
            throw new ObjReaderException("Failed to parse float value.", lineInd);
        }
    }

    protected static Polygon parseFace(
            ArrayList<String> words,
            int lineInd,
            Model result
    ) {
        if (words.size() < 3)
            throw new ObjReaderException("Polygon must have at least 3 vertices.", lineInd);


        ArrayList<Integer> v = new ArrayList<>();
        ArrayList<Integer> vt = new ArrayList<>();
        ArrayList<Integer> vn = new ArrayList<>();

        boolean hasVt = false, hasVn = false;

        for (String w : words) {
            FaceTriple triple = parseFaceWord(w, lineInd);

            v.add(resolveIndex(triple.v, result.getVertices().size(), lineInd));

            if (triple.vt != null) {
                hasVt = true;
                vt.add(resolveIndex(triple.vt, result.getTextureVertices().size(), lineInd));
            }

            if (triple.vn != null) {
                hasVn = true;
                vn.add(resolveIndex(triple.vn, result.getNormals().size(), lineInd));
            }
        }

        Polygon p = new Polygon();
        p.setVertexIndices(v);

        if (hasVt) p.setTextureVertexIndices(vt);
        if (hasVn) p.setNormalIndices(vn);

        return p;
    }

    protected static class FaceTriple {
        Integer v, vt, vn;
        FaceTriple(Integer v, Integer vt, Integer vn) { this.v = v; this.vt = vt; this.vn = vn; }
    }

    protected static FaceTriple parseFaceWord(String word, int lineInd) {
        String[] arr = word.split("/", -1);

        if (arr.length < 1 || arr.length > 3)
            throw new ObjReaderException("Invalid face element format.", lineInd);

        Integer v = parseIndex(arr[0], lineInd);

        Integer vt = null;
        Integer vn = null;

        if (arr.length >= 2 && !arr[1].isEmpty())
            vt = parseIndex(arr[1], lineInd);

        if (arr.length == 3 && !arr[2].isEmpty())
            vn = parseIndex(arr[2], lineInd);

        return new FaceTriple(v, vt, vn);
    }

    protected static Integer parseIndex(String s, int lineInd) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new ObjReaderException("Failed to parse index: '" + s + "'", lineInd);
        }
    }

    protected static int resolveIndex(int index, int listSize, int lineInd) {
        if (listSize == 0)
            throw new ObjReaderException("Face references data that does not exist.", lineInd);

        if (index > 0) {
            int zeroBased = index - 1;
            if (zeroBased >= listSize)
                throw new ObjReaderException("Face index out of range.", lineInd);
            return zeroBased;
        }

        int resolved = listSize + index;
        if (resolved < 0 || resolved >= listSize)
            throw new ObjReaderException("Relative index out of range.", lineInd);

        return resolved;
    }

    protected static void validateModel(Model m) {
        if (m.getVertices().isEmpty())
            throw new ObjReaderException("OBJ file contains no vertices.", 0);
        if (m.getPolygons().isEmpty())
            throw new ObjReaderException("OBJ file contains no faces.", 0);
    }

    private static String removeBOM(String text) {
        if (text.startsWith("\uFEFF")) {
            return text.substring(1);
        }
        return text;
    }
}
