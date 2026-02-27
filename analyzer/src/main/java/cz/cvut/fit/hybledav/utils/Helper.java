package cz.cvut.fit.hybledav.utils;

import java.io.*;

/**
 * Utility class providing helper methods for path manipulation and stream conversion.
 */
public class Helper {

    /**
     * Converts an array of path segments into a prefix path string.
     *
     * @param path the array of path segments
     * @return the concatenated prefix path string
     */
    public static String toPrefixPath(String... path) {
        StringBuilder sb = new StringBuilder();
        for (String s : path) {
            sb.append(s).append("/");
        }
        return sb.toString();
    }

    /**
     * Converts an array of path segments into an object path string.
     *
     * @param path the array of path segments
     * @return the concatenated object path string
     */
    public static String toObjectPath(String... path) {
        StringBuilder sb = new StringBuilder();
        for (String s : path) {
            sb.append(s).append("/");
        }
        return sb.deleteCharAt(sb.length() - 1).toString();
    }

    /**
     * Converts an InputStream to a String.
     *
     * @param inputStream the InputStream to be converted
     * @return the resulting String
     * @throws IOException if an I/O error occurs
     */
    public static String streamToString(InputStream inputStream) throws IOException {
        BufferedInputStream bis = new BufferedInputStream(inputStream);
        return cz.cvut.fit.hybledav.Helper.streamToString(bis);
    }
}