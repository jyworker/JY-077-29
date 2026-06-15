package com.github.yildizmy.service;

import com.github.yildizmy.config.MessageSourceConfig;
import com.github.yildizmy.domain.entity.Transaction;
import com.github.yildizmy.dto.mapper.TransactionRequestMapper;
import com.github.yildizmy.dto.mapper.TransactionResponseMapper;
import com.github.yildizmy.dto.request.TransactionRequest;
import com.github.yildizmy.dto.response.CommandResponse;
import com.github.yildizmy.dto.response.TransactionResponse;
import com.github.yildizmy.exception.NoSuchElementFoundException;
import com.github.yildizmy.repository.TransactionRepository;
import com.github.yildizmy.util.EncryptionUtil;
import com.github.yildizmy.util.SensitiveInfoDetector;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static com.github.yildizmy.common.MessageKeys.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionService {

    private final MessageSourceConfig messageConfig;
    private final TransactionRepository transactionRepository;
    private final TransactionRequestMapper transactionRequestMapper;
    private final TransactionResponseMapper transactionResponseMapper;
    private final EncryptionUtil encryptionUtil;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public TransactionResponse findById(long id) {
        return transactionRepository.findById(id)
                .map(transactionResponseMapper::toTransactionResponse)
                .orElseThrow(() -> new NoSuchElementFoundException(messageConfig.getMessage(ERROR_TRANSACTION_NOT_FOUND)));
    }

    @Transactional(readOnly = true)
    public TransactionResponse findByReferenceNumber(UUID referenceNumber) {
        return transactionRepository.findByReferenceNumber(referenceNumber)
                .map(transactionResponseMapper::toTransactionResponse)
                .orElseThrow(() -> new NoSuchElementFoundException(messageConfig.getMessage(ERROR_TRANSACTION_NOT_FOUND)));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> findAllByUserId(Long userId) {
        final List<Transaction> transactions = transactionRepository.findAllByUserId(userId);
        if (transactions.isEmpty())
            throw new NoSuchElementFoundException(messageConfig.getMessage(ERROR_NO_RECORDS));

        return transactions.stream().map(transactionResponseMapper::toTransactionResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> findAll(Pageable pageable) {
        final Page<Transaction> transactions = transactionRepository.findAll(pageable);
        if (transactions.isEmpty())
            throw new NoSuchElementFoundException(messageConfig.getMessage(ERROR_NO_RECORDS));

        return transactions.map(transactionResponseMapper::toTransactionResponse);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> searchByDescription(String keyword, Pageable pageable) {
        final Page<Transaction> transactions = transactionRepository.findByDescriptionContainingIgnoreCase(keyword, pageable);
        if (transactions.isEmpty())
            throw new NoSuchElementFoundException(messageConfig.getMessage(ERROR_NO_RECORDS));

        return transactions.map(transactionResponseMapper::toTransactionResponse);
    }

    @Transactional(readOnly = true)
    public TransactionResponse findByIdWithDecryptedDescription(long id) {
        final Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementFoundException(messageConfig.getMessage(ERROR_TRANSACTION_NOT_FOUND)));

        TransactionResponse response = transactionResponseMapper.toTransactionResponse(transaction);

        if (Boolean.TRUE.equals(transaction.getHasSensitiveInfo())
                && transaction.getDescriptionEncrypted() != null
                && !transaction.getDescriptionEncrypted().isEmpty()) {
            String decryptedDescription = encryptionUtil.decrypt(transaction.getDescriptionEncrypted());
            response.setDescription(decryptedDescription);
        }

        auditLogService.logAction("DECRYPT_DESCRIPTION", id,
                "Auditor viewed decrypted description for transaction id: " + id);

        return response;
    }

    public CommandResponse create(TransactionRequest request) {
        final Transaction transaction = transactionRequestMapper.toTransaction(request);

        String description = request.getDescription();
        boolean hasSensitiveInfo = SensitiveInfoDetector.containsSensitiveInfo(description);

        if (hasSensitiveInfo) {
            String encryptedDescription = encryptionUtil.encrypt(description);
            String maskedDescription = SensitiveInfoDetector.mask(description);

            transaction.setDescription(maskedDescription);
            transaction.setDescriptionEncrypted(encryptedDescription);
            transaction.setHasSensitiveInfo(true);
        } else {
            transaction.setDescription(description);
            transaction.setDescriptionEncrypted(null);
            transaction.setHasSensitiveInfo(false);
        }

        transactionRepository.save(transaction);

        log.info(messageConfig.getMessage(INFO_TRANSACTION_CREATED,
                transaction.getFromWallet().getIban(),
                transaction.getToWallet().getIban(),
                transaction.getAmount()));

        auditLogService.logAction("CREATE_TRANSACTION", transaction.getId(),
                "Transaction created with reference: " + transaction.getReferenceNumber()
                        + (hasSensitiveInfo ? " (contains sensitive info, masked)" : ""));

        return CommandResponse.builder().id(transaction.getId()).build();
    }
}
