package com.arcana.backend.table;

import com.arcana.backend.table.model.Mesa;
import com.arcana.backend.table.model.StatusMesa;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record MesaResponseDto(

        Long id,
        String name,
        String description,
        StatusMesa status,
        Long masterId,
        String masterName,
        List<ParticipanteDto> participants,
        List<Long> npcIds,
        LocalDateTime createdAt,
        LocalDateTime capaAtualizadaEm,
        boolean capaOculta

) {
    public record ParticipanteDto(
            Long userId,
            String displayName,
            String role,
            Long characterId,
            LocalDateTime fotoAtualizadaEm
    ) {}

    public static MesaResponseDto from(Mesa m) {
        return from(m, Map.of(), null);
    }

    public static MesaResponseDto from(Mesa m, Map<Long, LocalDateTime> fotosAtualizadasEm,
                                       EstadoDaCapa capa) {
        List<ParticipanteDto> parts = m.getParticipants() == null ? List.of() :
                m.getParticipants().stream()
                        .map(p -> new ParticipanteDto(
                                p.getUserId(),
                                p.getDisplayName(),
                                p.getRole(),
                                p.getCharacterId(),
                                fotosAtualizadasEm.get(p.getUserId())))
                        .toList();

        return new MesaResponseDto(
                m.getId(),
                m.getName(),
                m.getDescription(),
                m.getStatus(),
                m.getMasterId(),
                m.getMasterName(),
                parts,
                m.getNpcIds() != null ? m.getNpcIds() : List.of(),
                m.getCreatedAt(),
                capa != null ? capa.atualizadaEm() : null,
                capa != null && capa.oculta()
        );
    }
}
