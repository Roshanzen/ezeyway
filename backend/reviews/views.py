from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import AllowAny
from rest_framework.response import Response
from rest_framework.views import APIView

from accounts.permissions import IsCustomerMember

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
