package br.edu.utfpr.dainf.storage;

import java.io.InputStream;

/**
 * Objeto aberto para leitura. {@code size} é -1 quando o storage não informa o tamanho.
 */
public record StoredObject(InputStream content, String contentType, long size) {
}
