package com.tenderai.tenderai_auth.dto;

public record RejetEmailRequest(
        String email,
        String prenom,
        String raison
) {}
