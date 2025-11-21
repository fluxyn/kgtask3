package com.cgvsu.objreader;

import com.cgvsu.math.Vector2f;
import com.cgvsu.math.Vector3f;
import com.cgvsu.model.Model;
import com.cgvsu.model.Polygon;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;

public class ObjReaderTest {
    @Test
    public void testParseVertex_Valid() {
        var args = new ArrayList<>(Arrays.asList("1.5", "2.5", "3.5"));
        Vector3f v = ObjReader.parseVertex(args, 1);
        Assertions.assertEquals(new Vector3f(1.5f, 2.5f, 3.5f), v);
    }

    @Test
    public void testParseVertex_TooFew() {
        var args = new ArrayList<>(Arrays.asList("1", "2"));
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.parseVertex(args, 3)
        );
        Assertions.assertTrue(ex.getMessage().contains("Vertex must contain exactly 3 numbers"));
    }

    @Test
    public void testParseVertex_TooMany() {
        var args = new ArrayList<>(Arrays.asList("1", "2", "3", "4"));
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.parseVertex(args, 3)
        );
        Assertions.assertTrue(ex.getMessage().contains("Vertex must contain exactly 3 numbers"));
    }

    @Test
    public void testParseVertex_InvalidFormat() {
        var args = new ArrayList<>(Arrays.asList("abc", "2", "3"));
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.parseVertex(args, 4)
        );
        Assertions.assertTrue(ex.getMessage().contains("Failed to parse float"));
    }

    @Test
    public void testParseTextureVertex_Valid() {
        var args = new ArrayList<>(Arrays.asList("0.3", "0.8"));
        Vector2f v = ObjReader.parseTextureVertex(args, 1);
        Assertions.assertEquals(new Vector2f(0.3f, 0.8f), v);
    }

    @Test
    public void testParseTextureVertex_InvalidCount() {
        var args = new ArrayList<>(Arrays.asList("0.3"));
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.parseTextureVertex(args, 5)
        );
        Assertions.assertTrue(ex.getMessage().contains("Texture vertex must contain exactly 2 numbers"));
    }

    @Test
    public void testParseNormal_Valid() {
        var args = new ArrayList<>(Arrays.asList("1", "0", "-1"));
        Vector3f v = ObjReader.parseNormal(args, 2);
        Assertions.assertEquals(new Vector3f(1f, 0f, -1f), v);
    }

    @Test
    public void testParseNormal_InvalidNumber() {
        var args = new ArrayList<>(Arrays.asList("1", "abc", "0"));
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.parseNormal(args, 7)
        );
        Assertions.assertTrue(ex.getMessage().contains("Failed to parse float"));
    }

    @Test
    public void testParseFaceWord_v() { // f 3
        ObjReader.FaceTriple t = ObjReader.parseFaceWord("3", 1);
        Assertions.assertEquals(3, t.v);
        Assertions.assertNull(t.vt);
        Assertions.assertNull(t.vn);
    }

    @Test
    public void testParseFaceWord_v_vt() { // f 3/4
        ObjReader.FaceTriple t = ObjReader.parseFaceWord("3/4", 1);
        Assertions.assertEquals(3, t.v);
        Assertions.assertEquals(4, t.vt);
        Assertions.assertNull(t.vn);
    }

    @Test
    public void testParseFaceWord_v_vn() { // f 5//7
        ObjReader.FaceTriple t = ObjReader.parseFaceWord("5//7", 1);
        Assertions.assertEquals(5, t.v);
        Assertions.assertNull(t.vt);
        Assertions.assertEquals(7, t.vn);
    }

    @Test
    public void testParseFaceWord_v_vt_vn() { // f 1/2/3
        ObjReader.FaceTriple t = ObjReader.parseFaceWord("1/2/3", 1);
        Assertions.assertEquals(1, t.v);
        Assertions.assertEquals(2, t.vt);
        Assertions.assertEquals(3, t.vn);
    }

    @Test
    public void testParseFaceWord_InvalidFormat() {
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.parseFaceWord("1/2/3/4", 10)
        );
        Assertions.assertTrue(ex.getMessage().contains("Invalid face element format"));
    }

    @Test
    public void testParseFaceWord_InvalidInt() {
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.parseFaceWord("a/b/c", 11)
        );
        Assertions.assertTrue(ex.getMessage().contains("Failed to parse index"));
    }

    /* ---------------------- INDEX RESOLVE TESTS ---------------------- */

    @Test
    public void testResolveIndex_Positive() {
        Assertions.assertEquals(0, ObjReader.resolveIndex(1, 3, 1));
        Assertions.assertEquals(2, ObjReader.resolveIndex(3, 3, 1));
    }

    @Test
    public void testResolveIndex_PositiveOutOfRange() {
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.resolveIndex(5, 3, 1)
        );
        Assertions.assertTrue(ex.getMessage().contains("index out of range"));
    }

    @Test
    public void testResolveIndex_Relative() {
        Assertions.assertEquals(3, ObjReader.resolveIndex(-1, 4, 1));
        Assertions.assertEquals(2, ObjReader.resolveIndex(-2, 4, 1));
    }

    @Test
    public void testResolveIndex_RelativeOutOfRange() {
        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.resolveIndex(-10, 3, 1)
        );
        Assertions.assertTrue(ex.getMessage().contains("Relative index out of range"));
    }

    @Test
    public void testRead_ValidOBJ() {
        String obj = """
                v 0 0 0
                v 1 0 0
                v 0 1 0
                f 1 2 3
                """;

        Model m = ObjReader.read(obj);

        Assertions.assertEquals(3, m.getVertices().size());
        Assertions.assertEquals(1, m.getPolygons().size());

        Polygon p = m.getPolygons().get(0);
        Assertions.assertEquals(Arrays.asList(0,1,2), p.getVertexIndices());
    }

    @Test
    public void testRead_NoVertices() {
        String obj = """
                f 1 2 3
                """;

        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.read(obj)
        );
        System.out.println(ex.getMessage());
        Assertions.assertTrue(ex.getMessage().contains("Face references data that does not exist."));
    }

    @Test
    public void testRead_NoFaces() {
        String obj = """
                v 0 0 0
                v 1 0 0
                """;

        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.read(obj)
        );
        Assertions.assertTrue(ex.getMessage().contains("contains no faces"));
    }

    @Test
    public void testRead_FaceIndexOutOfRange() {
        String obj = """
                v 0 0 0
                f 2 3 4
                """;

        ObjReaderException ex = Assertions.assertThrows(
                ObjReaderException.class,
                () -> ObjReader.read(obj)
        );
        Assertions.assertTrue(ex.getMessage().contains("Face index out of range"));
    }

    @Test
    public void testRead_RelativeIndices() {
        String obj = """
                v 0 0 0
                v 1 0 0
                v 0 1 0
                f -1 -2 -3
                """;

        Model m = ObjReader.read(obj);

        Polygon p = m.getPolygons().get(0);
        Assertions.assertEquals(Arrays.asList(2,1,0), p.getVertexIndices());
    }
}
