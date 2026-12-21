import { Observable } from 'rxjs';
import { Image } from './image';

/**
 * Imagens guardadas no storage (RustFS). Tudo passa pela API, autenticado:
 * o navegador não acessa o bucket direto.
 */
export interface StorageService {
  /** Conteúdo da imagem. Para usar em <img>, gere uma URL com URL.createObjectURL. */
  get(objectName: string): Observable<Blob>;

  /** Envia a imagem para a pasta temporária; ela é movida ao salvar o registro. */
  upload(file: File): Observable<Image>;

  /** Remove uma imagem temporária (ainda não vinculada a um registro). */
  delete(objectName: string): Observable<void>;
}
