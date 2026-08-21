export interface LigneMatrice {
  exigence: string;
  niveau: string;
  conformite: string;
  preuve: string;
  commentaire: string;
}

export interface MatriceConformite {
  appelOffresId: number;
  scoreConformite: number;
  lignes: LigneMatrice[];
}
