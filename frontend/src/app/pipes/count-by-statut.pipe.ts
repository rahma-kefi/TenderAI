import { Pipe, PipeTransform } from '@angular/core';
import { AppelOffres } from '../models/appel-offres.model';

@Pipe({
  name: 'countByStatut',
  standalone: true,
  pure: false
})
export class CountByStatutPipe implements PipeTransform {
  transform(items: AppelOffres[], statut: string): number {
    if (!items) return 0;
    return items.filter(ao => ao.statut === statut).length;
  }
}
