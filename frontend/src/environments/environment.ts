export const environment = {
  production: false,
  apiBaseUrl: 'http://localhost:8080/api',   // via la Gateway, jamais le backend en direct
  keycloak: {
    url: 'http://localhost:8081',
    realm: 'tenderai',
    clientId: 'tenderai-backend'
  }
};
