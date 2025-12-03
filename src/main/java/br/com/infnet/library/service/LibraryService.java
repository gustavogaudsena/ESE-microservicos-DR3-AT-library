package br.com.infnet.library.service;

import br.com.infnet.library.dto.CreateLoanRequest;
import br.com.infnet.library.dto.CreateLoanResponse;
import br.com.infnet.library.exception.BookNotAvailableException;
import br.com.infnet.library.model.Loan;
import br.com.infnet.library.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Instant;


@Service
@RequiredArgsConstructor
@Slf4j
public class LibraryService {

    private final LoanRepository loanRepository;

    public Mono<CreateLoanResponse> createLoan(CreateLoanRequest dto) {
        // Verificar se usuário tem créditos via openFeign

        return isBookAvailable(dto.getBookId())
                .flatMap(available -> {
                    if (!available) {
                        return Mono.error(new BookNotAvailableException());
                    }

                    Loan newLoan = Loan.builder()
                            .userId(dto.getUserId())
                            .bookId(dto.getBookId())
                            .lendAt(Instant.now())
                            .dueDate(Instant.now().plusSeconds(7 * 24 * 60 * 60)) // 7 dias
                            .status(Loan.LoanStatus.NORMAL)
                            .build();

                    return loanRepository.save(newLoan);
                })
                .map(this::toResponse);
    }

    private Mono<Boolean> isBookAvailable(java.util.UUID bookId) {
        return loanRepository.findByBookIdAndStatus(bookId, Loan.LoanStatus.NORMAL)
                .map(loan -> false)  // Se encontrou empréstimo ativo, não está disponível
                .defaultIfEmpty(true); // Se não encontrou, está disponível
    }

    private CreateLoanResponse toResponse(Loan loan) {
        return new CreateLoanResponse(
                loan.getUserId(),
                loan.getBookId(),
                loan.getDueDate().toString(),
                loan.getStatus()
        );
    }
}
