# Tuần 1 – Nghiệp vụ ngân hàng và thiết kế database

Tài liệu này là bản thiết kế Tuần 1 đã được người dùng duyệt và các quyết định thiết kế đã được chốt. Phạm vi là sổ cái và giao dịch nội bộ mô phỏng; không kết nối hệ thống bên ngoài.

## 1. Phạm vi và quyết định đã chốt

- Không cho phép thấu chi; chưa có holds/reservations. Số dư khả dụng bằng số dư đã ghi sổ.
- Nạp/rút được mô phỏng bằng tài khoản hệ thống đối ứng `CASH`/`CLEARING`.
- Đảo giao dịch bị từ chối nếu tài khoản cần ghi nợ không đủ tiền.
- Mỗi tài khoản và giao dịch chỉ dùng một loại tiền; giao dịch phải khớp loại tiền hai tài khoản.
- Giao dịch nội bộ có kết quả nghiệp vụ `POSTED` hoặc `REJECTED`; không có `PENDING`.
- Không sửa/xóa bút toán đã ghi sổ. Điều chỉnh bằng giao dịch đảo mới.

## 2. Khái niệm nghiệp vụ

### Debit và Credit

Debit (ghi nợ) và Credit (ghi có) là hai phía của bút toán; chúng không đồng nghĩa cố định với “tiền ra” và “tiền vào” cho mọi loại tài khoản. Theo quy ước kế toán:

- Tài khoản tài sản `CASH`: debit làm tăng, credit làm giảm.
- Tài khoản nghĩa vụ tiền gửi của khách hàng: credit làm tăng số dư khách hàng, debit làm giảm.
- Do đó, nạp tiền mô phỏng ghi debit `CASH`, credit tài khoản khách hàng.
- Rút tiền mô phỏng ghi debit tài khoản khách hàng, credit `CASH`.
- Chuyển khoản nội bộ ghi debit tài khoản khách gửi, credit tài khoản khách nhận.

Mỗi journal phải cân bằng theo từng currency: tổng debit bằng tổng credit. Mọi entry lưu số tiền dương theo đơn vị nhỏ nhất; cột `side` mới thể hiện debit hay credit. Không dùng `float`/`double` cho tiền.

### Ledger và số dư

Ledger là hồ sơ tài chính gốc, gồm journal headers và các entry bất biến. `bank_accounts.posted_balance_minor` là bản chiếu số dư để đọc/kiểm tra nhanh, được cập nhật cùng transaction với ledger. Số dư khách hàng được tính theo quy ước tài khoản nghĩa vụ: tổng credit trừ tổng debit. Đối soát có thể tính lại số dư này từ ledger.

### Transaction và Journal

`bank_transactions` mô tả ý định/nghiệp vụ (transfer, deposit, withdrawal, reversal) và kết quả. `journal_entries` cùng `ledger_entries` ghi ảnh hưởng tài chính. Transaction bị `REJECTED` không có journal; transaction `POSTED` có đúng một journal cho MVP. Journal cho phép nhiều dòng, nhưng mỗi nghiệp vụ MVP hiện tạo hai dòng. Một reversal là transaction mới trỏ về transaction gốc, không thay đổi transaction/journal gốc.

Chỉ business rejection sau khi request qua validation cơ bản (ví dụ không đủ số dư hoặc tài khoản không hoạt động) được lưu thành `REJECTED` cùng lý do từ chối và kết quả idempotency. Lỗi cấu trúc/validation cơ bản bị từ chối trước khi tạo transaction record. Lỗi hạ tầng làm database transaction rollback; khi đó có thể không tồn tại transaction record. Retry cùng idempotency key sau lỗi hạ tầng có thể thực hiện lại.

## 3. Yêu cầu nghiệp vụ cốt lõi

1. Chỉ tài khoản `ACTIVE` được dùng cho giao dịch tiền; tài khoản nguồn phải có đủ số dư.
2. Số tiền phải lớn hơn 0, nằm trong giới hạn hệ thống và dùng currency của tài khoản.
3. Chuyển khoản không được gửi tiền vào chính tài khoản nguồn.
4. Nạp tiền: debit tài khoản `CASH` tương ứng currency, credit tài khoản khách hàng.
5. Rút tiền: debit tài khoản khách hàng, credit tài khoản `CASH` tương ứng currency.
6. Chuyển khoản: debit nguồn, credit đích; cả hai cùng currency.
7. Reversal toàn phần tạo các entry cùng số tiền, đảo bên so với journal gốc. MVP chỉ cho phép một reversal toàn phần cho mỗi transaction gốc.
8. Reversal cần kiểm tra đủ tiền ở tài khoản sẽ bị debit; nếu không đủ thì từ chối.
9. API có idempotency key theo caller và operation. Key trùng, request hash trùng: trả lại kết quả đã lưu. Key trùng nhưng hash khác: từ chối conflict.
10. Mọi dữ liệu tài chính của thao tác đã POSTED, projection số dư, idempotency outcome và outbox event commit nguyên tử.

## 4. Mô hình miền đề xuất

| Entity | Trách nhiệm | Ghi chú |
|---|---|---|
| `Customer` | Hồ sơ và trạng thái khách hàng | Tách dữ liệu định danh khỏi dữ liệu tài chính; chỉ lưu thông tin cần thiết. |
| `BankAccount` | Tài khoản khách hàng, currency, trạng thái, balance projection | Ánh xạ tới một customer ledger account. |
| `LedgerAccount` | Đích ghi sổ với loại account và currency | Gồm customer account và system account `CASH`. Có normal side để tính số dư. |
| `BankTransaction` | Nghiệp vụ và kết quả `POSTED`/`REJECTED` | Các loại: `DEPOSIT`, `WITHDRAWAL`, `TRANSFER`, `REVERSAL`. |
| `JournalEntry` | Header của một posting | Một journal cho mỗi transaction đã POSTED ở MVP. |
| `LedgerEntry` | Debit/credit line bất biến | Tối thiểu hai dòng cho mỗi journal; schema hỗ trợ nhiều dòng, MVP hiện tạo hai dòng. |
| `IdempotencyRecord` | Khử trùng lặp yêu cầu API | Unique theo caller scope, operation scope, key; lưu request hash và outcome. |
| `OutboxEvent` | Sự kiện để phát sau commit | Tạo cùng transaction với posting; publisher nằm ở tuần 5. |
| `AuditRecord` | Lịch sử hành động bảo mật/vận hành | Không thay thế ledger; tránh lưu dữ liệu nhạy cảm không cần thiết. |
| `ReconciliationRun/Issue` | Kết quả đối soát và sai lệch | Sẽ triển khai tuần 6; schema có thể chốt ở giai đoạn đó. |

## 5. ERD đề xuất

```mermaid
erDiagram
    CUSTOMERS ||--o{ BANK_ACCOUNTS : owns
    BANK_ACCOUNTS ||--|| LEDGER_ACCOUNTS : maps_to
    BANK_TRANSACTIONS ||--o| JOURNAL_ENTRIES : posts_as
    BANK_TRANSACTIONS o|--o| BANK_TRANSACTIONS : reverses
    JOURNAL_ENTRIES ||--|{ LEDGER_ENTRIES : contains
    LEDGER_ACCOUNTS ||--o{ LEDGER_ENTRIES : receives
    BANK_TRANSACTIONS ||--o{ IDEMPOTENCY_RECORDS : outcome_for
    BANK_TRANSACTIONS ||--o{ OUTBOX_EVENTS : emits
```

`CASH` là ledger account hệ thống, không thuộc `bank_accounts` hoặc customer. Với transaction `POSTED`, journal có từ hai ledger entries trở lên; các nghiệp vụ MVP hiện tạo hai entries. Với `REJECTED`, không có journal. Idempotency key được ràng buộc theo caller/operation; quan hệ tới transaction có thể chưa có nếu request rollback do lỗi hạ tầng.

## 6. Lược đồ PostgreSQL đề xuất

Sử dụng UUID primary keys, `timestamptz`, currency code chuẩn hóa như `VND` và số tiền đơn vị nhỏ nhất kiểu `BIGINT`. Người dùng đã chọn `BIGINT`; không lưu decimal tiền dạng floating point.

### `customers`

- `id UUID PRIMARY KEY`
- `customer_no TEXT NOT NULL UNIQUE`
- `customer_type TEXT NOT NULL` – ví dụ `PERSON`, `BUSINESS`
- `status TEXT NOT NULL` – ví dụ `ACTIVE`, `SUSPENDED`, `CLOSED`
- `created_at`, `updated_at TIMESTAMPTZ NOT NULL`

### `ledger_accounts`

- `id UUID PRIMARY KEY`
- `account_code TEXT NOT NULL UNIQUE`
- `account_type TEXT NOT NULL` – `CUSTOMER_LIABILITY`, `CASH_ASSET`
- `currency_code CHAR(3) NOT NULL`
- `normal_side TEXT NOT NULL CHECK (normal_side IN ('DEBIT','CREDIT'))`
- `status TEXT NOT NULL`
- Unique composite `(id, currency_code)` để hỗ trợ foreign key khớp currency nếu cần.

Tài khoản khách hàng có normal side `CREDIT`; tài khoản `CASH` có normal side `DEBIT`. Tạo sẵn system ledger account `CASH` cho mỗi currency được hỗ trợ.

### `bank_accounts`

- `id UUID PRIMARY KEY`
- `customer_id UUID NOT NULL REFERENCES customers(id)`
- `ledger_account_id UUID NOT NULL UNIQUE REFERENCES ledger_accounts(id)`
- `account_no TEXT NOT NULL UNIQUE`
- `currency_code CHAR(3) NOT NULL`
- `status TEXT NOT NULL CHECK (status IN ('PENDING','ACTIVE','FROZEN','CLOSED'))`
- `posted_balance_minor BIGINT NOT NULL DEFAULT 0 CHECK (posted_balance_minor >= 0)`
- `version BIGINT NOT NULL DEFAULT 0`
- `created_at`, `updated_at TIMESTAMPTZ NOT NULL`

Ràng buộc bổ sung nên bảo đảm ledger account được ánh xạ có loại `CUSTOMER_LIABILITY` và cùng currency; có thể dùng composite foreign key sau khi chốt migration. `version` hỗ trợ optimistic locking nếu sau này cần, dù luồng ghi tiền chính dùng row lock.

### `bank_transactions`

- `id UUID PRIMARY KEY`
- `transaction_ref TEXT NOT NULL UNIQUE`
- `transaction_type TEXT NOT NULL CHECK (transaction_type IN ('DEPOSIT','WITHDRAWAL','TRANSFER','REVERSAL'))`
- `status TEXT NOT NULL CHECK (status IN ('POSTED','REJECTED'))`
- `currency_code CHAR(3) NOT NULL`
- `amount_minor BIGINT NOT NULL CHECK (amount_minor > 0)`
- `source_account_id UUID NULL REFERENCES bank_accounts(id)`
- `destination_account_id UUID NULL REFERENCES bank_accounts(id)`
- `reversal_of_transaction_id UUID NULL REFERENCES bank_transactions(id)`
- `rejection_code TEXT NULL`
- `initiated_by TEXT NOT NULL`, `created_at TIMESTAMPTZ NOT NULL`, `posted_at TIMESTAMPTZ NULL`
- `CHECK (source_account_id IS NULL OR destination_account_id IS NULL OR source_account_id <> destination_account_id)`
- Type-aware CHECK đề xuất: transfer cần source + destination; deposit chỉ cần destination; withdrawal chỉ cần source; reversal trỏ tới transaction gốc.
- Unique partial index trên `reversal_of_transaction_id` cho reversal để giới hạn một reversal toàn phần/giao dịch gốc.

Quy tắc “transaction POSTED phải có journal, REJECTED không có journal” liên quan nhiều bảng nên không thể biểu đạt bằng CHECK thông thường; bảo đảm trong posting service và cân nhắc deferred trigger nếu muốn kiểm soát tại DB.

### `journal_entries`

- `id UUID PRIMARY KEY`
- `transaction_id UUID NOT NULL UNIQUE REFERENCES bank_transactions(id)`
- `currency_code CHAR(3) NOT NULL`
- `posted_at TIMESTAMPTZ NOT NULL`
- `description TEXT NULL`

### `ledger_entries`

- `id UUID PRIMARY KEY`
- `journal_entry_id UUID NOT NULL REFERENCES journal_entries(id)`
- `line_no SMALLINT NOT NULL`
- `ledger_account_id UUID NOT NULL REFERENCES ledger_accounts(id)`
- `currency_code CHAR(3) NOT NULL`
- `side TEXT NOT NULL CHECK (side IN ('DEBIT','CREDIT'))`
- `amount_minor BIGINT NOT NULL CHECK (amount_minor > 0)`
- `created_at TIMESTAMPTZ NOT NULL`
- `UNIQUE (journal_entry_id, line_no)`

Schema cho phép mỗi journal có từ hai line trở lên, mỗi line thuộc một ledger account; các nghiệp vụ MVP hiện tạo đúng hai line. Currency của line phải khớp journal và ledger account. Tổng debit phải bằng tổng credit trước commit; CHECK thông thường không tính tổng qua nhiều dòng. Có thể xác minh trong posting service và bổ sung deferred constraint trigger nếu muốn DB cũng từ chối journal không cân bằng.

### `idempotency_records`

- `id UUID PRIMARY KEY`
- `caller_scope TEXT NOT NULL`
- `operation_scope TEXT NOT NULL`
- `idempotency_key TEXT NOT NULL`
- `request_hash TEXT NOT NULL`
- `transaction_id UUID NULL REFERENCES bank_transactions(id)`
- `outcome_status TEXT NOT NULL CHECK (outcome_status IN ('IN_PROGRESS','POSTED','REJECTED'))`
- `response_snapshot JSONB NULL`
- `created_at TIMESTAMPTZ NOT NULL`, `expires_at TIMESTAMPTZ NULL`
- `UNIQUE (caller_scope, operation_scope, idempotency_key)`

`IN_PROGRESS` chỉ là trạng thái đồng bộ hóa bản ghi idempotency trong khi request đang được xử lý; không phải trạng thái nghiệp vụ của bank transaction. Cần thiết kế cách xử lý concurrent request cùng key và retention trước khi triển khai.

### `outbox_events` và `audit_records`

- Outbox: `id UUID`, aggregate type/id, event type, payload JSONB, `created_at`, `published_at NULL`, `attempt_count`, `last_error` tùy chính sách. Index các event chưa publish.
- Audit: `id UUID`, actor, action, target type/id, request/correlation ID, timestamp, metadata đã redacted. Không đưa secrets hoặc dữ liệu định danh thừa vào audit.

Reconciliation tables được chốt chi tiết ở tuần 6; tuần 1 chỉ xác định quan hệ và yêu cầu không sửa lịch sử ledger khi phát hiện discrepancy.

## 7. Transaction lifecycle

```text
Request received
  ├─ key đã xử lý + request hash khớp ──> trả kết quả đã lưu
  ├─ key đã tồn tại + hash khác ────────> từ chối conflict
  └─ key mới
       ├─ vi phạm quy tắc nghiệp vụ ─────> lưu REJECTED + lý do (không có journal)
       ├─ hợp lệ ────────────────────────> ghi journal/entries + balance + outbox; POSTED; commit
       └─ lỗi hạ tầng ──────────────────> rollback; có thể không có transaction record
```

Không có trạng thái nghiệp vụ `PENDING`. API có thể trả lỗi validation trước khi tạo transaction, tùy quyết định contract API ở giai đoạn sau. Business rejection như không đủ tiền được lưu để retry cùng idempotency key nhận lại cùng kết quả.

## 8. Luồng ghi sổ mẫu

| Nghiệp vụ | Debit | Credit |
|---|---|---|
| Nạp mô phỏng | `CASH` | Tài khoản khách hàng |
| Rút mô phỏng | Tài khoản khách hàng | `CASH` |
| Chuyển khoản | Tài khoản gửi | Tài khoản nhận |
| Đảo | Đảo side của từng line giao dịch gốc | Đảo side của từng line giao dịch gốc |

Mỗi dòng mang cùng `amount_minor` cho nghiệp vụ hai line. Reversal tạo transaction/journal mới; ví dụ nếu gốc debit A, credit B thì đảo debit B, credit A. Trước khi đảo phải xác minh B đủ số dư cho khoản bị debit.

## 9. Nhất quán và concurrency

- Mọi debit customer account khóa dòng `bank_accounts` bằng row-level lock trước khi đọc balance và giữ đến commit.
- Transfer/reversal khóa tất cả customer account liên quan theo thứ tự ID cố định để tránh deadlock.
- Kiểm tra số dư sau khi lấy khóa; cập nhật số dư và ghi ledger trong cùng transaction.
- Chỉ một đường ghi sổ được phép cập nhật `posted_balance_minor`; ledger entry không được sửa/xóa.
- Idempotency unique constraint xử lý tranh chấp tạo key; request cùng key cần chờ/đọc kết quả của request thắng cuộc.
- Mọi journal được kiểm tra cân bằng, khớp currency và đủ số line trước commit.
- Outbox nằm cùng transaction; publish thành công nhưng chưa đánh dấu có thể dẫn đến giao trùng, nên consumer khử trùng lặp.
- Reconciliation so sánh projection với ledger và tạo issue; không tự sửa ledger.

## 10. Trạng thái duyệt và quyết định đã chốt

Người dùng đã duyệt thiết kế nghiệp vụ, mô hình miền, ERD, schema đề xuất và quy tắc nhất quán trong tài liệu này. Các lựa chọn kỹ thuật được chốt:

1. **Đã chốt:** Dùng `BIGINT` cho số tiền đơn vị nhỏ nhất.
2. **Đã chốt:** Chỉ lưu business rejection sau khi request qua validation cơ bản; lỗi cấu trúc/validation cơ bản không tạo transaction record.
3. **Đã chốt:** Schema journal hỗ trợ nhiều line; nghiệp vụ MVP hiện tạo hai line. Thiết kế này cho phép mở rộng cho phí/thuế sau này.

**Tuần 1 hoàn tất:** người dùng đã duyệt thiết kế và chốt các lựa chọn kỹ thuật còn lại. Chưa viết application code; bước tiếp theo là chuyển sang Tuần 2 khi người dùng yêu cầu.
