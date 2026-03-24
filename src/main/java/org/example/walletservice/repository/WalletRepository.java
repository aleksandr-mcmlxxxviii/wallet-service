package org.example.walletservice.repository;

import org.example.walletservice.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Репозиторий для работы с сущностью Wallet.
 */
@Repository
public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    /**
     * Проверяет существование кошелька по идентификатору.
     *
     * @param id идентификатор кошелька
     * @return true если кошелек существует
     */
    @Override
    @NonNull
    boolean existsById(@NonNull UUID id);
}
