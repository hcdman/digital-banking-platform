# Digital Banking Platform with Core Ledger Engine

## Mục tiêu dự án

Xây dựng một nền tảng ngân hàng số theo hướng portfolio, thể hiện năng lực Java Backend Engineer trong lĩnh vực Banking. Dự án ưu tiên tính đúng đắn tài chính, tính nhất quán giao dịch, thiết kế miền rõ ràng và khả năng kiểm thử.

## Công nghệ dự kiến

- Java 21, Spring Boot 3, Spring Security
- PostgreSQL, Spring Data JPA / Hibernate, Flyway
- Redis, RabbitMQ
- JUnit 5, Mockito, Testcontainers
- Docker, Docker Compose, Maven

## Kiến trúc và phạm vi

- Bắt đầu bằng Modular Monolith, chia module: Identity, Customer, Account, Transaction, Ledger, Notification và Reconciliation.
- Chỉ mô phỏng giao dịch nội bộ; không tích hợp cổng thanh toán, chuyển khoản liên ngân hàng, KYC/AML hay hệ thống bên ngoài.
- Các tài khoản `CASH`/`CLEARING` là tài khoản đối ứng mô phỏng trong sổ cái, không đại diện cho kết nối tiền thật.
- Phạm vi ban đầu: quản lý khách hàng và tài khoản, nạp/rút mô phỏng, chuyển khoản nội bộ, ghi sổ kép, vòng đời giao dịch, idempotency, đảo giao dịch, audit, outbox, thông báo nội bộ và đối soát hằng ngày.
- Chưa triển khai ứng dụng ngay. Trước tiên cần duyệt yêu cầu nghiệp vụ, mô hình miền, ERD, schema, luồng chuyển khoản và các quy tắc nhất quán. Chỉ bắt đầu viết code sau khi người dùng xem xét và đồng ý thiết kế.

## Nguyên tắc nghiệp vụ và kỹ thuật

- Ledger là nguồn dữ liệu tài chính chính; số dư lưu trên tài khoản chỉ là bản chiếu để đọc nhanh và kiểm tra giao dịch.
- Mọi journal phải cân bằng theo từng loại tiền: tổng debit bằng tổng credit.
- Tiền được lưu ở đơn vị nhỏ nhất bằng `BIGINT`, không dùng số thực dấu phẩy động.
- Bút toán đã ghi sổ là bất biến. Sửa sai bằng giao dịch đảo có liên kết với giao dịch gốc.
- Giao dịch nội bộ cập nhật transaction, journal, ledger entries, số dư chiếu, idempotency và outbox trong cùng ACID transaction.
- Khóa các tài khoản liên quan theo thứ tự ổn định khi kiểm tra số dư và ghi nợ để tránh chi tiêu vượt số dư và giảm deadlock.
- Idempotency được bảo vệ bởi unique constraint ở PostgreSQL; cùng khóa và cùng payload trả lại kết quả cũ, cùng khóa nhưng payload khác bị từ chối.
- Outbox được commit cùng giao dịch; publisher/consumer phải xử lý được giao sự kiện ít nhất một lần và message trùng.
- Cấm thấu chi và chưa hỗ trợ giữ tiền ở phiên bản đầu; số dư khả dụng bằng số dư đã ghi sổ.
- Mô phỏng nạp/rút bằng bút toán đối ứng với các tài khoản hệ thống `CASH`/`CLEARING`.
- Từ chối đảo giao dịch nếu tài khoản nhận không đủ số dư để hoàn trả; không tạo số dư âm hoặc khoản nợ trong phiên bản đầu.
- Chỉ hỗ trợ một loại tiền cho mỗi tài khoản và giao dịch; từ chối chuyển khoản khác loại tiền.
- Giao dịch nội bộ dùng trạng thái nghiệp vụ cuối `POSTED` hoặc `REJECTED`; không lưu trạng thái `PENDING`. Thành công thì commit toàn bộ, bị từ chối do quy tắc nghiệp vụ thì không ghi sổ. Lỗi hạ tầng có thể rollback và không nhất thiết tạo được bản ghi `REJECTED`.
- Chỉ lưu business rejection sau khi request qua validation cơ bản (ví dụ không đủ số dư); lỗi cấu trúc/validation cơ bản không tạo transaction record.

## Kế hoạch 8 tuần

### Tuần 1 – Banking Domain & Database Design

**Mục tiêu:** Chốt khái niệm, quy tắc nghiệp vụ và bất biến trước khi viết code.

- Tìm hiểu và thống nhất Account, Ledger, Debit, Credit, số dư ghi sổ và số dư khả dụng.
- Xác định phạm vi mô phỏng nạp tiền, rút tiền, chuyển khoản nội bộ và đảo giao dịch.
- Thiết kế ERD và quan hệ giữa Customer, BankAccount, LedgerAccount, BankTransaction, JournalEntry và LedgerEntry.
- Xác định vòng đời và trạng thái giao dịch; phân biệt giao dịch nội bộ nguyên tử với trạng thái chờ dành cho tích hợp ngoài trong tương lai.
- Thiết kế PostgreSQL schema, khóa ngoại, unique constraints, check constraints, chỉ mục ban đầu và chính sách bất biến của ledger.
- Ghi lại quyết định về loại tiền, thấu chi, số dư, idempotency và chính sách đảo giao dịch.

**Kết quả cần có:** Tài liệu yêu cầu nghiệp vụ, ERD, mô hình miền và schema database được người dùng duyệt.

**Tài liệu thiết kế tuần 1:** [WEEK1_DESIGN.md](WEEK1_DESIGN.md). Thiết kế nghiệp vụ, mô hình miền, ERD, schema đề xuất, quy tắc nhất quán và các lựa chọn kỹ thuật đã được người dùng duyệt. Tuần 1 hoàn tất; chưa viết application code. Chỉ chuyển sang tuần tiếp theo khi người dùng yêu cầu.

### Tuần 2 – Customer & Account Management

**Mục tiêu:** Quản lý khách hàng, xác thực/phân quyền và vòng đời tài khoản.

- Thiết kế authentication và authorization với các vai trò phù hợp như customer, operator và admin.
- Xây dựng đăng ký và quản lý thông tin khách hàng.
- Xây dựng quy trình mở tài khoản và sinh mã tài khoản.
- Quản lý trạng thái tài khoản: `PENDING`, `ACTIVE`, `FROZEN`, `CLOSED`.
- Định nghĩa thao tác nào được phép theo trạng thái tài khoản.
- Ghi audit cho các thay đổi quan trọng và bảo vệ dữ liệu nhạy cảm.

**Trạng thái:** Tuần 2 đã được triển khai trong mã nguồn Spring Boot. API đăng ký/đăng nhập JWT, hồ sơ khách hàng, mở tài khoản `PENDING`, duyệt/chuyển trạng thái bởi operator/admin và audit đã có. Hướng dẫn chạy/API nằm trong [README.md](README.md). Biên dịch Maven đã thành công; cần cấu hình PostgreSQL và JWT secret để chạy ứng dụng.

**Kết quả cần có:** Người dùng được xác thực, phân quyền và có thể mở/xem/quản lý tài khoản theo quyền hạn.

### Tuần 3 – Core Ledger Engine

**Mục tiêu:** Xây dựng cơ chế ghi sổ kép chính xác và bất biến.

- Định nghĩa quy tắc debit/credit và cách biểu diễn trong journal.
- Tạo journal entries và ledger entries cho giao dịch.
- Thiết lập các tài khoản sổ cái hệ thống mô phỏng như `CASH` hoặc `CLEARING`.
- Tính số dư từ ledger và cập nhật bản chiếu số dư tài khoản trong cùng transaction.
- Kiểm tra journal cân bằng theo loại tiền trước khi ghi sổ.
- Ngăn ứng dụng sửa hoặc xóa bút toán đã ghi sổ.

**Kết quả cần có:** Có thể tạo bút toán cân bằng cho nghiệp vụ mô phỏng và lấy số dư tài khoản.

### Tuần 4 – Fund Transfer

**Mục tiêu:** Chuyển tiền an toàn khi retry hoặc có nhiều yêu cầu đồng thời.

- Xây dựng chuyển khoản nội bộ giữa hai tài khoản cùng loại tiền.
- Ghi transaction, journal, ledger entries và cập nhật số dư trong một database transaction.
- Kiểm soát đồng thời bằng cách khóa các tài khoản theo thứ tự ổn định trước khi kiểm tra tiền.
- Thêm idempotency để retry không tạo giao dịch trùng; từ chối tái sử dụng key với payload khác.
- Xây dựng đảo giao dịch bằng journal mới có debit/credit ngược với journal gốc.
- Chốt và triển khai chính sách khi đảo khoản tiền mà người nhận đã sử dụng.

**Kết quả cần có:** Chuyển khoản không thể ghi nợ một phía, không vượt số dư và xử lý retry an toàn.

### Tuần 5 – Event-driven Processing

**Mục tiêu:** Phát và xử lý sự kiện nội bộ đáng tin cậy sau khi giao dịch commit.

- Dùng RabbitMQ cho sự kiện nội bộ.
- Ghi Transactional Outbox trong cùng database transaction với giao dịch ngân hàng.
- Xây dựng publisher đọc và phát các outbox event chưa xử lý.
- Xây dựng idempotent consumer để chịu được message giao trùng.
- Mô phỏng xử lý notification sau khi giao dịch thành công.
- Theo dõi trạng thái gửi, lỗi và số lần retry.

**Kết quả cần có:** Sự kiện và thông báo được xử lý bất đồng bộ mà không làm broker trở thành nguồn xác định giao dịch đã commit hay chưa.

### Tuần 6 – Reconciliation & Security

**Mục tiêu:** Phát hiện sai lệch và củng cố kiểm soát bảo mật/nghiệp vụ.

- Xây dựng tác vụ đối soát định kỳ giữa số dư chiếu tài khoản và tổng từ ledger.
- Lưu reconciliation run và danh sách discrepancy để điều tra; không âm thầm sửa lịch sử ledger.
- Thêm transaction limits và quy tắc kiểm tra trước khi ghi sổ.
- Hoàn thiện audit logs cho thao tác nhạy cảm.
- Rà soát role-based access control và quyền sở hữu tài khoản.
- Kiểm tra dữ liệu nhạy cảm không bị lộ trong log hoặc API response.

**Kết quả cần có:** Đối soát có thể phát hiện sai lệch; các kiểm soát truy cập, hạn mức và kiểm toán được áp dụng.

### Tuần 7 – Testing & Optimization

**Mục tiêu:** Kiểm tra quy tắc nghiệp vụ, lỗi hệ thống và hành vi đồng thời.

- Viết unit tests cho domain rules và nghiệp vụ ghi sổ.
- Viết integration tests với PostgreSQL và RabbitMQ thông qua Testcontainers.
- Kiểm thử nhiều chuyển khoản đồng thời từ cùng tài khoản để bảo đảm không chi tiêu vượt số dư.
- Kiểm thử retry cùng idempotency key và trường hợp key bị dùng lại với payload khác.
- Kiểm thử rollback, lỗi phát sự kiện và consumer nhận message trùng.
- Đánh giá truy vấn thường dùng, chỉ mục và điểm nghẽn database.

**Kết quả cần có:** Bộ kiểm thử bao phủ các luồng tiền trọng yếu, cùng ghi nhận các kết quả tối ưu hóa.

### Tuần 8 – Deployment & Documentation

**Mục tiêu:** Đóng gói dự án để người khác có thể chạy, hiểu và đánh giá.

- Hoàn thiện Docker Compose cho ứng dụng, PostgreSQL, Redis và RabbitMQ.
- Thiết lập CI/CD để build và chạy kiểm thử tự động.
- Cân nhắc triển khai lên AWS nếu phù hợp với mục tiêu portfolio và ngân sách.
- Viết tài liệu API bằng Swagger/OpenAPI.
- Viết hướng dẫn khởi chạy, cấu hình môi trường và dữ liệu mẫu.
- Hoàn thiện tài liệu kiến trúc, ERD, luồng chuyển khoản và các quyết định kỹ thuật.

**Kết quả cần có:** Dự án chạy được theo hướng dẫn, có tài liệu kỹ thuật và bản trình diễn.

## Các mốc rà soát

- **Cuối tuần 1:** Duyệt yêu cầu, ERD, schema và bất biến tài chính trước khi code.
- **Cuối tuần 3:** Kiểm tra ledger engine tạo được journal cân bằng và số dư chính xác.
- **Cuối tuần 4:** Kiểm tra chuyển khoản, khóa đồng thời, idempotency và đảo giao dịch.
- **Cuối tuần 7:** Rà soát kiểm thử và các kịch bản lỗi.
- **Cuối tuần 8:** Rà soát tài liệu và bản chạy trình diễn.

## Các quyết định nghiệp vụ và thiết kế đã chốt

Các quyết định ban đầu đã được chốt:

1. Cấm thấu chi và chưa hỗ trợ giữ tiền; số dư khả dụng bằng số dư ghi sổ.
2. Nạp/rút được mô phỏng bằng tài khoản đối ứng `CASH`/`CLEARING`.
3. Từ chối đảo giao dịch nếu tài khoản nhận không đủ số dư để hoàn trả.
4. Một loại tiền cho mỗi tài khoản và giao dịch; không hỗ trợ chuyển khoản khác loại tiền.
5. Giao dịch nội bộ kết thúc ở `POSTED` hoặc `REJECTED`, không có trạng thái `PENDING`. Lỗi hạ tầng có thể rollback mà không tạo bản ghi `REJECTED`.
6. Chỉ lưu business rejection sau khi request qua validation cơ bản; lỗi cấu trúc/validation cơ bản không tạo transaction record.
7. Schema journal hỗ trợ nhiều line; nghiệp vụ MVP hiện tạo hai line mỗi journal.

## Hướng dẫn tiếp tục ở chat khác

Đọc file này trước khi tiếp tục. Phạm vi đã xác nhận là mô phỏng giao dịch nội bộ, không tích hợp hệ thống bên ngoài. Các quyết định nghiệp vụ và thiết kế ban đầu đã được người dùng chốt; thiết kế tuần 1 ở `WEEK1_DESIGN.md` đã được duyệt và tuần 1 hoàn tất. Chưa viết application code. Chuyển sang tuần 2 khi người dùng yêu cầu. Nếu còn điểm chưa rõ, hỏi người dùng từng câu một.
