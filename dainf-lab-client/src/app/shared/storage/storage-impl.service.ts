import { HttpParams } from '@angular/common/http';
import { map, Observable } from 'rxjs';
import { BaseService } from '../services/base.service';
import { Image } from './image';
import { StorageService } from './storage.service';

/**
 * Cliente dos endpoints de imagem da API (`{url}/images`). A API valida perfil
 * e nome do arquivo e lê/grava no RustFS pela rede interna.
 */
export class StorageImplService extends BaseService implements StorageService {
  private readonly _url: string;
  public readonly bucket: string;

  constructor(url: string, bucket: string) {
    super();
    this._url = url;
    this.bucket = bucket;
  }

  get(objectName: string): Observable<Blob> {
    return this._http.get(`${this._url}/images`, {
      params: new HttpParams().set('name', objectName),
      responseType: 'blob',
    });
  }

  upload(file: File): Observable<Image> {
    const form = new FormData();
    form.append('file', file, file.name);
    return this._http.post<Image>(`${this._url}/images`, form).pipe(
      map((image) => ({
        ...image,
        bucket: image.bucket ?? this.bucket,
        contentType: image.contentType ?? file.type,
        originalName: file.name,
      })),
    );
  }

  delete(objectName: string): Observable<void> {
    return this._http.delete<void>(`${this._url}/images`, {
      params: new HttpParams().set('name', objectName),
    });
  }
}
