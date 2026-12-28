from django.shortcuts import get_object_or_404
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import AllowAny
from rest_framework.response import Response
from rest_framework.views import APIView

from accounts.permissions import IsApprovedVendor, IsCustomerMember

from .models import Review
from .serializers import ReviewSerializer


class ReviewListCreateView(APIView):
    def get_permissions(self):
        if self.request.method == "POST":
            return [IsCustomerMember()]
        return [AllowAny()]

    @extend_schema(responses=ReviewSerializer(many=True))
    def get(self, request):
        qs = Review.objects.select_related("store", "customer").order_by("-created_at")
        store_id = request.query_params.get("store_id")
        if store_id:
            qs = qs.filter(store_id=store_id)
        data = ReviewSerializer(qs[:100], many=True).data
        return Response({"count": len(data), "results": data})

    @extend_schema(request=ReviewSerializer, responses=ReviewSerializer)
    def post(self, request):
        serializer = ReviewSerializer(data=request.data, context={"request": request})
        serializer.is_valid(raise_exception=True)
        voucher = serializer.validated_data["voucher"]
        review = serializer.save(customer=request.user, store=voucher.offer.store)
        return Response(ReviewSerializer(review).data, status=status.HTTP_201_CREATED)


class ReviewReplyView(APIView):
    permission_classes = [IsApprovedVendor]

    def patch(self, request, pk):
        review = get_object_or_404(Review.objects.select_related("store__vendor"), pk=pk, store__vendor__user=request.user)
        reply = str(request.data.get("merchant_reply") or "").strip()
        if not reply:
            return Response({"detail": "merchant_reply cannot be empty."}, status=status.HTTP_400_BAD_REQUEST)
        review.merchant_reply = reply
        review.save(update_fields=["merchant_reply", "updated_at"])
        return Response(ReviewSerializer(review).data, status=status.HTTP_200_OK)
