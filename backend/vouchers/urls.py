from django.urls import path

from .views import CustomerVoucherListView, VoucherClaimView, VoucherVerifyView

urlpatterns = [
    path("mine/", CustomerVoucherListView.as_view(), name="customer-vouchers-mine"),
    path("claim/", VoucherClaimView.as_view(), name="voucher-claim"),
    path("verify/", VoucherVerifyView.as_view(), name="voucher-verify"),
]
