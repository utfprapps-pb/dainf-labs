package br.edu.utfpr.dainf.storage;

import br.edu.utfpr.dainf.exception.StorageException;

public class StorageObjectNotFoundException extends StorageException {

    public StorageObjectNotFoundException(String message) {
        super(message);
    }
}
