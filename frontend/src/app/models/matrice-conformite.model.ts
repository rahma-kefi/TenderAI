export interface LigneMatrice {
  categorie: string;
  libelle: string;
  niveau: string;
  conformite: string;
  justification: string;
  action_requise: string;
  page_source: number;
}

export interface MatriceConformite {
  appelOffresId: number;
  scoreConformite: number;
  lignes: LigneMatrice[];
}
