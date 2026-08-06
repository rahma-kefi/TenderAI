import { Pipe, PipeTransform } from '@angular/core';
import { DemandeInscriptionResponse } from '../models/demande-inscription.model';

@Pipe({
  name: 'countByStatutVal',
  standalone: true,
  pure: false
})
export class CountByStatutValPipe implements PipeTransform {
  transform(items: DemandeInscriptionResponse[], statut: string): number {
    if (!items) return 0;
    return items.filter(d => d.statutValidation === statut).length;
  }
}
