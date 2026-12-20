package com.ledgerpk.admin;

import com.ledgerpk.transfer.TransferDirection;
import com.ledgerpk.transfer.TransferService;
import com.ledgerpk.transfer.TransferSummary;
import com.ledgerpk.user.UserService;
import com.ledgerpk.user.UserSummary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** A user's recent transfers for the admin screen, with the name and phone of the other side. */
@Service
public class AdminTransferService {

    private final TransferService transfers;
    private final UserService users;

    public AdminTransferService(TransferService transfers, UserService users) {
        this.transfers = transfers;
        this.users = users;
    }

    public List<AdminTransferRow> recentOf(UUID userId) {
        List<TransferSummary> recent = transfers.recentOf(userId);
        Set<UUID> people = recent.stream()
                .flatMap(t -> Stream.of(t.senderUserId(), t.receiverUserId()))
                .collect(Collectors.toSet());
        Map<UUID, UserSummary> byId = users.summariesOf(people);   // one query for every name, not one per row
        return recent.stream().map(t -> {
            boolean sent = t.senderUserId().equals(userId);
            UserSummary other = byId.get(sent ? t.receiverUserId() : t.senderUserId());
            return new AdminTransferRow(t.transferId(), t.createdAt(), sent ? TransferDirection.SENT : TransferDirection.RECEIVED,
                    other.fullName(), other.phone(), t.amount(), t.status(), t.failureCode(), t.reversed());
        }).toList();
    }
}
