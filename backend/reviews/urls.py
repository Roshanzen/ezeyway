from django.urls import path

from .views import ReviewListCreateView, ReviewReplyView

urlpatterns = [
    path("", ReviewListCreateView.as_view(), name="reviews-list-create"),
    path("<uuid:pk>/reply/", ReviewReplyView.as_view(), name="reviews-reply"),
]
